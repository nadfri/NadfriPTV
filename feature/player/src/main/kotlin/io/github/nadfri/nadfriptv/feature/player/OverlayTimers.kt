package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.domain.playback.PlayerTimings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The two timers of the player (SPEC-UX § 5): controls hide after 5 s without a key, the resume
 * window starts on its own after 6 s.
 */
internal class OverlayTimers(
    private val scope: CoroutineScope,
    private val model: MutableStateFlow<PlayerModel>,
) {
    private var hideControls: Job? = null
    private var resumeCountdown: Job? = null

    /** Shows the controls, or keeps them 5 s more when they are already up. */
    fun showControls() {
        if (model.value.overlay !is PlayerOverlay.None && model.value.overlay !is PlayerOverlay.Controls) return
        model.update { it.copy(overlay = PlayerOverlay.Controls) }
        hideControls?.cancel()
        hideControls =
            scope.launch {
                delay(PlayerTimings.CONTROLS_HIDE_MS)
                model.update { if (it.overlay is PlayerOverlay.Controls) it.copy(overlay = PlayerOverlay.None) else it }
            }
    }

    /** From the settings bubble: the controls again, for 5 s; the focus goes back to the bubble's button. */
    fun backToControls() {
        model.update { it.copy(overlay = PlayerOverlay.Controls) }
        showControls()
    }

    /** Opens the resume window; [onTimeout] resumes when nobody answered. */
    fun askResume(positionMs: Long, durationMs: Long, onTimeout: () -> Unit) {
        val seconds = (PlayerTimings.RESUME_AUTOSTART_MS / MS_PER_SECOND).toInt()
        model.update { it.copy(overlay = PlayerOverlay.Resume(positionMs, durationMs, seconds)) }
        resumeCountdown?.cancel()
        resumeCountdown =
            scope.launch {
                for (left in seconds - 1 downTo 0) {
                    delay(MS_PER_SECOND)
                    val overlay = model.value.overlay as? PlayerOverlay.Resume ?: return@launch
                    if (overlay.secondsLeft == null) return@launch
                    model.update { it.copy(overlay = overlay.copy(secondsLeft = left)) }
                }
                onTimeout()
            }
    }

    /** ◀ ▶ in the resume window: moves the position by 30 s and stops the countdown. */
    fun adjustResume(deltaMs: Long) {
        resumeCountdown?.cancel()
        model.update { current ->
            val overlay = current.overlay as? PlayerOverlay.Resume ?: return@update current
            val end = if (overlay.durationMs > 0) overlay.durationMs else Long.MAX_VALUE
            val moved = (overlay.positionMs + deltaMs).coerceIn(0, end)
            current.copy(overlay = overlay.copy(positionMs = moved, secondsLeft = null))
        }
    }

    fun cancel() {
        hideControls?.cancel()
        resumeCountdown?.cancel()
    }

    private companion object {
        const val MS_PER_SECOND = 1_000L
    }
}
