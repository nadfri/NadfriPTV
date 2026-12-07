package io.github.nadfri.nadfriptv.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import io.github.nadfri.nadfriptv.core.player.external.InstalledPlayers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lecteur (SPEC-UX § 5 and § 6): loads the content and decides where it starts (resume window,
 * player chosen by default). Following the playback and external players are left to helpers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = PlayerViewModel.Factory::class)
class PlayerViewModel
    @AssistedInject
    internal constructor(
        @Assisted request: PlayRequest?,
        @Assisted private val appLanguage: String,
        private val loader: PlayableLoader,
        private val session: PlaybackSession,
        private val repository: PlayerRepository,
        players: InstalledPlayers,
        handoff: ExternalHandoff,
    ) : ViewModel() {
        private val engine = session.engine
        private val gallery = request == null
        private val model = MutableStateFlow(PlayerModel(loading = !gallery))
        private var opening: Job? = null

        /** The gallery's stream is shown full screen: it plays in the default player, as from the Guide. */
        private var fullscreen = false
        private val timers = OverlayTimers(viewModelScope, model)
        private val follower = PlaybackFollower(viewModelScope, model, session, ::open, ::leave)
        private var url: String? = null
        private val seeks = SeekChain(viewModelScope, model, engine)
        private val external =
            ExternalPlayback(viewModelScope, model, session, repository, players, handoff, { url }, ::playHere)

        /**
         * The position, read twice a second while playing; only while the screen is shown. Paused, it is read
         * again when a seek is over, or the bar would go back to where the pause began.
         */
        private val positions: Flow<Long> =
            combine(engine.state.map { it.playing }, model.map { it.seekingTo }, ::Pair)
                .distinctUntilChanged()
                .flatMapLatest { (playing, _) ->
                    flow {
                        do {
                            emit(engine.positionMs)
                            if (playing) delay(TICK_MS)
                        } while (playing)
                    }
                }.onEach(follower::onProgress)

        val uiState: StateFlow<PlayerUiState> =
            combine(model, engine.state, engine.subtitles, repository.display, positions) { m, s, text, display, pos ->
                playerUiState(m, EngineSnapshot(s, text, display, pos), appLanguage)
            }.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                PlayerUiState(loading = !gallery),
            )

        /** What the video surface draws; created with the first stream. */
        val surfacePlayer get() = engine.surfacePlayer

        init {
            viewModelScope.launch {
                engine.state.collect { if (model.value.playable != null) follower.onState(it) }
            }
            request?.let(::open)
        }

        fun onEvent(event: PlayerEvent) {
            when (event) {
                PlayerEvent.KeyPressed -> timers.showControls()
                PlayerEvent.Back -> back()
                PlayerEvent.TogglePlay -> if (engine.state.value.playing) follower.pause() else engine.play()
                is PlayerEvent.SeekBy -> seeks.by(event.deltaMs)
                is PlayerEvent.SeekTo -> seeks.to(event.positionMs)
                is PlayerEvent.Skip -> follower.skip(event.step)
                is PlayerEvent.OpenSettings -> model.update { it.copy(overlay = PlayerOverlay.Settings(event.section)) }
                PlayerEvent.OpenChooser -> external.openChooser()
                is PlayerEvent.ChoosePlayer -> external.choose(event.app, event.always)
                PlayerEvent.Retry -> model.value.request?.let(::open)
                is PlayerEvent.Gallery -> onGalleryEvent(event)
                else -> onSecondaryEvent(event)
            }
        }

        private fun onSecondaryEvent(event: PlayerEvent) {
            when (event) {
                PlayerEvent.OpenChannels -> timers.openChannels()
                is PlayerEvent.SelectChannel -> follower.selectChannel(event.channelId)
                PlayerEvent.ExternalLaunched -> model.update { it.copy(externalLaunch = null) }
                is PlayerEvent.ExternalReturned -> external.returned(event.result)
                PlayerEvent.ResumeHere -> resumeHere()
                PlayerEvent.ResumeFromStart -> viewModelScope.launch { play(0) }
                is PlayerEvent.AdjustResume -> timers.adjustResume(event.deltaMs)
                is PlayerEvent.QuickSeek -> if (seeks.quick(event.forward)) timers.showSeekHint(event.forward)
                PlayerEvent.NextUpNow -> follower.skip(1)
                PlayerEvent.NextUpCancel -> model.update { it.copy(nextUpCancelled = true) }
                // A choice in the settings bubble: applied, and the bubble closes on the controls.
                else -> {
                    if (model.value.overlay is PlayerOverlay.Settings) timers.backToControls()
                    viewModelScope.launch { PlayerSettingsActions.apply(event, session, repository, ::open) }
                }
            }
        }

        private fun onGalleryEvent(event: PlayerEvent.Gallery) {
            if (!gallery) return
            when (event) {
                is PlayerEvent.StartPreview -> open(PlayRequest.Channel(event.channelId))
                // Still loading, [begin] will see [fullscreen]; already playing here, the default player takes over.
                PlayerEvent.Expand -> {
                    fullscreen = true
                    if (model.value.playable != null) {
                        viewModelScope.launch {
                            val app = external.defaultPlayer() ?: return@launch
                            opening?.cancel()
                            external.launch(app, 0)
                        }
                    }
                }
                PlayerEvent.ClosePreview -> {
                    fullscreen = false
                    if (model.value.request != null) {
                        opening?.cancel()
                        timers.cancel()
                        model.value = PlayerModel(loading = false)
                        url = null
                        session.stop()
                    }
                }
                PlayerEvent.PreviewRestored -> {
                    fullscreen = false
                    model.update {
                        if (it.overlay == PlayerOverlay.Away) PlayerModel(loading = false) else it.copy(exit = false)
                    }
                }
            }
        }

        private fun open(request: PlayRequest) {
            opening?.cancel()
            follower.loading()
            timers.cancel()
            val keepControls = request !is PlayRequest.Episode && model.value.overlay == PlayerOverlay.Controls
            val overlay = if (keepControls) PlayerOverlay.Controls else PlayerOverlay.None
            model.value = PlayerModel(request = request, overlay = overlay)
            if (keepControls) timers.showControls()
            opening =
                viewModelScope.launch {
                    val playable = loader.load(request)
                    val link = playable?.let { repository.streamUrl(it.playlistId, it.type, it.stream) }
                    url = link
                    follower.loaded()
                    when {
                        playable == null -> model.update { it.copy(loading = false, problem = PlayerProblem.NOT_FOUND) }
                        link == null -> model.update { it.copy(loading = false, problem = PlayerProblem.NO_CONNECTION) }
                        else -> begin(playable, request.start)
                    }
                }
        }

        private suspend fun begin(playable: Playable, start: PlayStart) {
            session.prepare(playable, appLanguage)
            session.noteChannelWatched()
            model.update { it.copy(loading = false, playable = playable) }
            val resumeAt = ResumeRules.resumeAt(playable.position)
            when {
                start == PlayStart.CHOOSE && !playable.live -> external.openChooser(beforePlayingAt = resumeAt ?: 0)
                playable.live || start == PlayStart.BEGINNING || resumeAt == null -> play(0)
                start == PlayStart.RESUME -> play(resumeAt)
                else -> timers.askResume(resumeAt, session.durationMs()) { resumeHere() }
            }
        }

        /** Plays here, or in the player the user chose to always use. */
        private suspend fun play(startMs: Long) {
            val playable = model.value.playable ?: return
            model.update { if (it.overlay is PlayerOverlay.Resume) it.copy(overlay = PlayerOverlay.None) else it }
            val app = if (gallery && !fullscreen) null else external.defaultPlayer()
            if (app == null) playHere(startMs) else external.launch(app, startMs)
        }

        private suspend fun playHere(startMs: Long) {
            val playable = model.value.playable ?: return
            val link = url ?: return
            if (!session.start(playable, link, startMs, appLanguage) && model.value.overlay != PlayerOverlay.Away) {
                session.stop()
                model.update { it.copy(problem = PlayerProblem.LIVE_TIMEOUT) }
            }
        }

        /** « Reprendre à… », or « Enregistrer » for a position estimated after another player. */
        private fun resumeHere() {
            val overlay = model.value.overlay as? PlayerOverlay.Resume ?: return
            viewModelScope.launch {
                if (overlay.estimated) {
                    session.savePosition(overlay.positionMs, overlay.durationMs)
                    model.update { it.copy(exit = true) }
                } else {
                    play(overlay.positionMs)
                }
            }
        }

        private fun back() {
            val overlay = model.value.overlay
            // With an error on screen, Back leaves at once, whatever is hidden under it; the chooser opened
            // from that error is over it, and goes back to it.
            val error = model.value.problem != null || engine.state.value.status == PlayerStatus.ERROR
            if (error && overlay !is PlayerOverlay.Chooser) return leave()
            when (overlay) {
                PlayerOverlay.None, PlayerOverlay.Away, is PlayerOverlay.Resume -> leave()
                is PlayerOverlay.Settings -> timers.backToControls()
                // Opened from a sheet, nothing plays behind the chooser: Back goes back to the sheet.
                is PlayerOverlay.Chooser -> if (external.waiting) leave(save = false) else timers.closeOverlay()
                PlayerOverlay.Controls, is PlayerOverlay.Channels -> timers.closeOverlay()
            }
        }

        /** [save] false leaves the remembered position alone (nothing was played). */
        private fun leave(save: Boolean = true) {
            viewModelScope.launch {
                if (!gallery) {
                    opening?.cancel()
                    if (save && model.value.overlay !is PlayerOverlay.Resume) session.savePosition()
                    session.stop()
                }
                model.update { it.copy(exit = true) }
            }
        }

        override fun onCleared() {
            timers.cancel()
            if (!gallery || model.value.request != null) engine.stop()
        }

        @AssistedFactory
        interface Factory {
            fun create(request: PlayRequest?, appLanguage: String): PlayerViewModel
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val TICK_MS = 500L
        }
    }
