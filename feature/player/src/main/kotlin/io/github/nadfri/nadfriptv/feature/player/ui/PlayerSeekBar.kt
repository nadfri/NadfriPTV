package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.playback.SeekScrub
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.feature.player.R

/**
 * The progress bar, reached with ▲ from the buttons. ◀ ▶ move a cursor (further the longer the key is
 * held) while the picture keeps playing; the video jumps there when the key is let go. Closing the
 * controls with Back drops a cursor not let go yet.
 */
@Composable
internal fun PlayerSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var target by remember { mutableStateOf<Long?>(null) }
    val shown = target ?: positionMs
    val fraction = if (durationMs > 0) (shown.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val description = stringResource(R.string.player_seek_bar)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(BarArea)
            .semantics {
                contentDescription = description
                stateDescription = clockText(shown)
            }.onKeyEvent { event ->
                scrub(event, target ?: positionMs, durationMs, onMove = { target = it }) {
                    target?.let(onSeek)
                    target = null
                }
            }.focusable(interactionSource = interaction),
        contentAlignment = Alignment.BottomStart,
    ) {
        Track(fraction, focused)
        if (focused) {
            val x = maxWidth * fraction
            Text(
                clockText(shown),
                style = MaterialTheme.typography.labelLarge,
                color = NpTheme.colors.background,
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .centeredAt(x)
                        .background(NpTheme.colors.textPrimary, NpDimens.SmallShape)
                        .padding(horizontal = NpDimens.SpaceS, vertical = 1.dp),
            )
        }
    }
}

/** ◀ ▶ move the cursor, their release or OK lets it go. Returns true when the key was used. */
private fun scrub(
    event: KeyEvent,
    fromMs: Long,
    durationMs: Long,
    onMove: (Long) -> Unit,
    onRelease: () -> Unit,
): Boolean {
    val forward =
        when (event.key) {
            Key.DirectionRight -> true
            Key.DirectionLeft -> false
            else -> null
        }
    val confirm = event.key in ConfirmKeys
    when {
        forward == null && !confirm -> return false
        event.type == KeyEventType.KeyUp -> onRelease()
        forward != null && event.type == KeyEventType.KeyDown ->
            onMove(SeekScrub.move(fromMs, forward, event.nativeKeyEvent.repeatCount, durationMs))
    }
    return true
}

private val ConfirmKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

@Composable
private fun Track(
    fraction: Float,
    focused: Boolean,
) {
    val colors = NpTheme.colors
    Canvas(Modifier.fillMaxWidth().height(ThumbSize)) {
        val thickness = (if (focused) FocusedTrack else Track).toPx()
        val top = (size.height - thickness) / 2
        val radius = CornerRadius(thickness / 2)
        drawRoundRect(colors.surface2, Offset(0f, top), Size(size.width, thickness), radius)
        drawRoundRect(colors.accent, Offset(0f, top), Size(size.width * fraction, thickness), radius)
        if (focused) {
            val center = Offset(size.width * fraction, size.height / 2)
            drawCircle(colors.textPrimary, ThumbSize.toPx() / 2, center)
            drawCircle(colors.accent, ThumbSize.toPx() / 2 + 2.dp.toPx(), center, style = Stroke(2.dp.toPx()))
        }
    }
}

/** Places an element so its middle sits [x] from the start, kept inside the bar. */
private fun Modifier.centeredAt(x: Dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0))
        val room = (constraints.maxWidth - placeable.width).coerceAtLeast(0)
        val left = (x.roundToPx() - placeable.width / 2).coerceIn(0, room)
        layout(constraints.maxWidth, placeable.height) { placeable.place(left, 0) }
    }

private val BarArea = 44.dp
private val ThumbSize = 16.dp
private val Track = 4.dp
private val FocusedTrack = 6.dp
