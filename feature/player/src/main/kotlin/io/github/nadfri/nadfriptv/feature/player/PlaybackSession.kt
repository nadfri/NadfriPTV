package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.domain.playback.DefaultTracks
import io.github.nadfri.nadfriptv.core.domain.playback.MediaTrack
import io.github.nadfri.nadfriptv.core.domain.playback.PlaybackSpeed
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.TrackChoice
import io.github.nadfri.nadfriptv.core.player.PlayerEngine
import io.github.nadfri.nadfriptv.core.player.PlayerState
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * The content playing in the built-in player: opens it at the remembered speed, applies the
 * default tracks once they are known (SPEC-UX § 5), remembers the user's choices and the position.
 */
internal class PlaybackSession
    @Inject
    constructor(
        val engine: PlayerEngine,
        private val repository: PlayerRepository,
        private val clock: Clock,
    ) {
        private var playable: Playable? = null
        private var appLanguage = DEFAULT_LANGUAGE
        private var remembered: TrackChoice? = null
        private var tracksApplied = false

        /** The content being played, here or in an external player. */
        fun prepare(playable: Playable, appLanguage: String) {
            this.playable = playable
            this.appLanguage = appLanguage
            tracksApplied = false
        }

        /**
         * Returns false when a live stream neither plays nor fails within [LIVE_START_TIMEOUT_MS]: some streams
         * stay stuck loading for ever. Playing counts even before a frame is drawn (no surface yet, audio only).
         */
        suspend fun start(playable: Playable, url: String, startMs: Long, appLanguage: String): Boolean {
            prepare(playable, appLanguage)
            val key = playable.memory?.storageKey
            remembered = key?.let { repository.tracks(it) }
            val speed = if (key == null) PlaybackSpeed.NORMAL else PlaybackSpeed.coerce(repository.speed(key))
            engine.open(url, startMs, speed, playable.live)
            return !playable.live ||
                withTimeoutOrNull(LIVE_START_TIMEOUT_MS) {
                    engine.state.first { it.hasStarted || it.playing || it.status == PlayerStatus.ERROR }
                } != null
        }

        /** Called on each player state: the first time tracks are listed, picks the default ones. */
        fun onState(state: PlayerState) {
            if (tracksApplied || state.audioTracks.isEmpty() && state.subtitleTracks.isEmpty()) return
            tracksApplied = true
            val choice =
                DefaultTracks.choose(
                    audio = state.audioTracks.map { MediaTrack(it.id, it.language) },
                    subtitles = state.subtitleTracks.map { MediaTrack(it.id, it.language) },
                    appLanguage = appLanguage,
                    remembered = remembered,
                )
            choice.audio?.let { engine.selectAudio(it.id) }
            engine.selectSubtitles(choice.subtitles?.id)
        }

        suspend fun selectAudio(id: String) {
            engine.selectAudio(id)
            remember(audioId = id, subtitleId = engine.state.value.selectedSubtitleId)
        }

        suspend fun selectSubtitles(id: String?) {
            engine.selectSubtitles(id)
            remember(audioId = engine.state.value.selectedAudioId, subtitleId = id)
        }

        suspend fun setSpeed(speed: Float) {
            engine.setSpeed(speed)
            playable?.memory?.let { repository.setSpeed(it.storageKey, speed) }
        }

        private suspend fun remember(audioId: String?, subtitleId: String?) {
            val key = playable?.memory?.storageKey ?: return
            val state = engine.state.value
            val choice =
                TrackChoice(
                    audioLanguage = state.audioTracks.firstOrNull { it.id == audioId }?.language,
                    subtitleLanguage = state.subtitleTracks.firstOrNull { it.id == subtitleId }?.language,
                    subtitlesOff = subtitleId == null,
                )
            remembered = choice
            repository.setTracks(key, choice)
        }

        /**
         * Saves where the user is (or [positionMs]). Nothing for live TV, nor before anything is known.
         * The duration may stay unknown (0) after an external player: the position is still worth keeping.
         */
        suspend fun savePosition(positionMs: Long = engine.positionMs, durationMs: Long = durationMs()) {
            val current = playable?.takeUnless { it.live } ?: return
            if (durationMs <= 0 && positionMs <= 0) return
            val position = if (durationMs > 0) positionMs.coerceIn(0, durationMs) else positionMs.coerceAtLeast(0)
            repository.savePosition(
                PlaybackPosition(current.type, current.contentId, position, durationMs.coerceAtLeast(0), clock.now()),
            )
        }

        /** A channel only notes when it was watched, for « Vus récemment »: live TV has no position. */
        suspend fun noteChannelWatched() {
            val current = playable?.takeIf { it.live } ?: return
            repository.savePosition(PlaybackPosition(current.type, current.contentId, 0, 0, clock.now()))
        }

        /** Duration from the player, else from the catalogue or the last saved position; 0 when unknown. */
        fun durationMs(): Long =
            engine.state.value.durationMs
                .takeIf { it > 0 }
                ?: playable?.durationHintMs?.takeIf { it > 0 }
                ?: playable?.position?.durationMs
                ?: 0

        fun stop() {
            engine.stop()
        }

        private companion object {
            const val DEFAULT_LANGUAGE = "fr"

            /** Far past a slow start (1 to 3 s on a TV box): only a stream that will never start. */
            const val LIVE_START_TIMEOUT_MS = 20_000L
        }
    }
