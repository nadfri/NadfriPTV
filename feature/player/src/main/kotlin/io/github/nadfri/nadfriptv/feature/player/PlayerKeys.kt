package io.github.nadfri.nadfriptv.feature.player

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import io.github.nadfri.nadfriptv.core.domain.playback.PlayerTimings

/**
 * The remote on the player (SPEC-UX § 5): with only the picture on screen, ◀ ▶ seek in a film or
 * episode, ▲ ▼ change channel on live TV, and OK shows the controls. Media keys work everywhere.
 * Back is taken here too: left to Compose, it would first move the focus to the screen root (a
 * focusable parent), and one press out of two would be lost. Returns true when the key was used here.
 */
internal object PlayerKeys {
    private val confirm = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)
    private val horizontal = setOf(Key.DirectionLeft, Key.DirectionRight)
    private val arrows = horizontal + setOf(Key.DirectionUp, Key.DirectionDown)

    fun handle(event: KeyEvent, state: PlayerUiState, onEvent: (PlayerEvent) -> Unit): Boolean =
        when {
            event.key == Key.Back -> {
                if (event.type == KeyEventType.KeyUp) onEvent(PlayerEvent.Back)
                true
            }
            event.type != KeyEventType.KeyDown -> false
            else -> keyDown(event.key, state, onEvent)
        }

    private fun keyDown(key: Key, state: PlayerUiState, onEvent: (PlayerEvent) -> Unit): Boolean {
        media(key)?.let {
            onEvent(it)
            return true
        }
        return when (state.overlay) {
            PlayerOverlay.Controls -> {
                // Any key keeps the controls up; the buttons still get it.
                onEvent(PlayerEvent.KeyPressed)
                false
            }
            PlayerOverlay.None -> state.nextUp == null && state.problem == null && bare(key, state, onEvent)
            else -> false
        }
    }

    private fun bare(key: Key, state: PlayerUiState, onEvent: (PlayerEvent) -> Unit): Boolean {
        when {
            state.live && key == Key.DirectionUp -> onEvent(PlayerEvent.Skip(1))
            state.live && key == Key.DirectionDown -> onEvent(PlayerEvent.Skip(-1))
            !state.live && !state.loading && state.durationMs > 0 && key in horizontal ->
                onEvent(PlayerEvent.QuickSeek(forward = key == Key.DirectionRight))
            key in confirm || key in arrows -> onEvent(PlayerEvent.KeyPressed)
            else -> return false
        }

        return true
    }

    private fun media(key: Key): PlayerEvent? =
        when (key) {
            Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> PlayerEvent.TogglePlay
            Key.MediaFastForward -> PlayerEvent.SeekBy(PlayerTimings.SEEK_STEP_MS)
            Key.MediaRewind -> PlayerEvent.SeekBy(-PlayerTimings.SEEK_STEP_MS)
            Key.MediaNext, Key.ChannelUp -> PlayerEvent.Skip(1)
            Key.MediaPrevious, Key.ChannelDown -> PlayerEvent.Skip(-1)
            else -> null
        }
}
