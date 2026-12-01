package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResult
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import io.github.nadfri.nadfriptv.core.player.external.InstalledPlayers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** « Lire avec… » and the player chosen by default (SPEC-UX § 6, screen 12). */
internal class ExternalPlayback(
    private val scope: CoroutineScope,
    private val model: MutableStateFlow<PlayerModel>,
    private val session: PlaybackSession,
    private val repository: PlayerRepository,
    private val players: InstalledPlayers,
    private val handoff: ExternalHandoff,
    private val url: () -> String?,
    /** Plays in the built-in player from a position. */
    private val playHere: suspend (startMs: Long) -> Unit,
) {
    /** Set when the chooser opens before anything plays (« Lire avec… » from a sheet): where to start. */
    private var waitingAt: Long? = null

    /** True while the chooser waits before anything plays: leaving it leaves the player. */
    val waiting get() = waitingAt != null

    fun openChooser(beforePlayingAt: Long? = null) {
        waitingAt = beforePlayingAt
        scope.launch {
            val defaultPackage = repository.preferences.first().defaultPlayerPackage
            val startMs = beforePlayingAt ?: if (model.value.playable?.live == true) 0 else session.engine.positionMs
            model.update {
                it.copy(
                    overlay =
                        PlayerOverlay.Chooser(
                            players.list(),
                            defaultPackage,
                            startMs,
                            remember =
                                beforePlayingAt != null,
                        ),
                )
            }
        }
    }

    /** The player the user always uses, when it is still installed; null plays here. */
    suspend fun defaultPlayer(): ExternalPlayerApp? =
        repository.preferences
            .first()
            .defaultPlayerPackage
            ?.let { pkg -> players.list().firstOrNull { it.packageName == pkg } }

    /** From the chooser: [app] null comes back to the built-in player. */
    fun choose(app: ExternalPlayerApp?, always: Boolean) {
        scope.launch {
            if (always) repository.setDefaultPlayer(app?.packageName, app?.label)
            val waiting = waitingAt
            waitingAt = null
            when {
                app == null -> {
                    model.update { it.copy(overlay = PlayerOverlay.None) }
                    if (waiting != null) playHere(waiting)
                }
                waiting != null -> launch(app, waiting)
                else -> {
                    val live = model.value.playable?.live == true
                    session.savePosition()
                    launch(app, if (live) 0 else session.engine.positionMs)
                }
            }
        }
    }

    /** Stops the built-in player and asks the screen to open [app] at [startMs]. */
    suspend fun launch(app: ExternalPlayerApp, startMs: Long) {
        val playable = model.value.playable ?: return
        val link = url() ?: return
        val duration = session.durationMs()
        session.stop()
        val launch = handoff.launch(app, link, playable.title, startMs, duration)
        model.update { it.copy(overlay = PlayerOverlay.Away, externalLaunch = launch) }
    }

    /** Back from the external player: leaves, or first offers to adjust an estimated position. */
    fun returned(result: ExternalResult) {
        scope.launch {
            val estimate = if (model.value.playable?.live == true) null else handoff.returned(result, session)
            model.update { if (estimate == null) it.copy(exit = true) else it.copy(overlay = estimate) }
        }
    }
}
