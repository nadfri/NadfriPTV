package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.domain.playback.SeekScrub
import io.github.nadfri.nadfriptv.core.player.PlayerEngine
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Seeks shown at once, and that add up: until the stream gets there, the next ± 30 s starts from where
 * the last one goes, not from where the player still is. Three quick presses make 90 s.
 */
internal class SeekChain(
    private val scope: CoroutineScope,
    private val model: MutableStateFlow<PlayerModel>,
    private val engine: PlayerEngine,
) {
    private var settle: Job? = null

    fun by(deltaMs: Long) = to((model.value.seekingTo ?: engine.positionMs) + deltaMs)

    fun quick(forward: Boolean): Boolean {
        val duration = engine.state.value.durationMs
        val current = model.value
        if (duration <= 0 || current.overlay != PlayerOverlay.None || current.playable?.live != false) return false
        val from = (current.seekingTo ?: engine.positionMs).coerceIn(0, duration)
        val target = SeekScrub.move(from, forward, repeatCount = 0, duration)
        val moved = target != from
        if (moved) to(target)
        return moved
    }

    fun to(target: Long) {
        val position = target.coerceAtLeast(0)
        engine.seekTo(position)
        model.update { it.copy(seekingTo = position) }
        settle?.cancel()
        settle =
            scope.launch {
                delay(SETTLE_MS)
                engine.state.first { it.status != PlayerStatus.BUFFERING }
                model.update { it.copy(seekingTo = null) }
            }
    }

    private companion object {
        /** Time left for another press to add to a seek before the player's position is trusted again. */
        const val SETTLE_MS = 1_500L
    }
}
