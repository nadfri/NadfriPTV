package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.domain.playback.NextUp
import io.github.nadfri.nadfriptv.core.player.PlayerState
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Follows what plays: saves the position every 10 s, goes on to the next episode when the card
 * reaches 0 or the episode ends, leaves at the end of a movie, and moves to the previous / next one.
 */
internal class PlaybackFollower(
    private val scope: CoroutineScope,
    private val model: MutableStateFlow<PlayerModel>,
    private val session: PlaybackSession,
    private val open: (PlayRequest) -> Unit,
    private val leave: () -> Unit,
) {
    private var lastSaveAt = 0L

    /** True from the end of a content (or a skip) until the next one is loaded: ends and skips fire once. */
    private var switching = false

    fun loading() {
        switching = true
        lastSaveAt = 0
    }

    fun loaded() {
        switching = false
    }

    fun onState(state: PlayerState) {
        session.onState(state)
        if (state.status == PlayerStatus.ENDED) onEnded()
    }

    fun onProgress(positionMs: Long) {
        val playable = model.value.playable?.takeUnless { it.live || !session.engine.state.value.playing } ?: return
        val duration = session.engine.state.value.durationMs
        val nextUpOver = !model.value.nextUpCancelled && NextUp.secondsLeft(positionMs, duration) == 0
        if (playable.next != null && nextUpOver) {
            skip(1)
        } else if (positionMs - lastSaveAt >= SAVE_EVERY_MS || positionMs < lastSaveAt) {
            lastSaveAt = positionMs
            scope.launch { session.savePosition(positionMs) }
        }
    }

    /** Previous / next episode or channel, after saving where the user is. */
    fun skip(step: Int) {
        val playable = model.value.playable
        val target = if (step < 0) playable?.previous else playable?.next
        if (target != null) switchTo(target)
    }

    fun selectChannel(channelId: Long) {
        val overlay = model.value.overlay as? PlayerOverlay.Channels ?: return
        if (overlay.options.none { it.channelId == channelId }) return
        if (channelId == overlay.currentChannelId) {
            model.update { it.copy(overlay = PlayerOverlay.None) }
        } else {
            switchTo(PlayRequest.Channel(channelId))
        }
    }

    private fun switchTo(target: PlayRequest) {
        if (switching) return
        switching = true
        session.engine.traceZap()
        scope.launch {
            session.savePosition()
            open(target)
        }
    }

    fun pause() {
        session.engine.pause()
        scope.launch { session.savePosition() }
    }

    /** The end of a movie leaves the player; an episode goes on to the next one unless the card was cancelled. */
    private fun onEnded() {
        val playable = model.value.playable
        if (playable == null || switching) return
        val goOn = playable.next != null && !model.value.nextUpCancelled
        scope.launch {
            val duration = session.durationMs()
            session.savePosition(duration, duration)
            if (goOn) skip(1) else leave()
        }
        switching = !goOn
    }

    private companion object {
        const val SAVE_EVERY_MS = 10_000L
    }
}
