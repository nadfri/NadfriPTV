package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerUiState
import io.github.nadfri.nadfriptv.feature.player.SettingsSection

/**
 * The choices of one setting in a bubble above its button, a tip pointing at it (P1). The focus stays
 * in the bubble: OK chooses and closes it, Back closes it, both on the controls (see PlayerViewModel).
 * [anchor] gives the button, in the coordinates of the screen (read at placement).
 */
@Composable
internal fun SettingsBubble(
    state: PlayerUiState,
    section: SettingsSection,
    anchor: () -> Rect?,
    onEvent: (PlayerEvent) -> Unit,
    languageTag: String,
) {
    val colors = NpTheme.colors
    val tipX = remember { mutableFloatStateOf(0f) }
    Column(
        Modifier
            .above(anchor, tipX)
            .bubbleTip(tipX, colors.surface1)
            .widthIn(min = BubbleMinWidth, max = BubbleMaxWidth)
            .heightIn(max = BubbleMaxHeight)
            .background(colors.surface1, NpDimens.LargeShape)
            .border(1.dp, colors.textPrimary.copy(alpha = 0.1f), NpDimens.LargeShape)
            // The arrows never leave the bubble for the buttons behind it.
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NpDimens.SpaceS, vertical = NpDimens.SpaceXs),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
    ) { SettingsChoices(state, section, onEvent, languageTag) }
}

private val BubbleMinWidth = 200.dp
private val BubbleMaxWidth = 320.dp
private val BubbleMaxHeight = 300.dp

/** Between the bubble and the top of its button, room for the tip and the focused button's ring. */
private val BubbleGap = 14.dp
private val TipSize = 8.dp
private val ScreenMargin: Dp = NpDimens.SpaceXl

/**
 * Places the bubble centred above [anchor], kept on screen; [tipX] gets where the tip goes in the
 * bubble (written at placement, read when drawing: no recomposition).
 */
private fun Modifier.above(anchor: () -> Rect?, tipX: MutableFloatState): Modifier =
    layout { measurable, constraints ->
        val bubble = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(constraints.maxWidth, constraints.maxHeight) {
            val margin = ScreenMargin.roundToPx()
            val target = anchor() ?: Rect(Offset(constraints.maxWidth / 2f, constraints.maxHeight.toFloat()), 0f)
            val maxX = (constraints.maxWidth - bubble.width - margin).coerceAtLeast(margin)
            val x = (target.center.x - bubble.width / 2f).toInt().coerceIn(margin, maxX)
            val y = (target.top - BubbleGap.toPx() - bubble.height).toInt().coerceAtLeast(margin)
            tipX.floatValue = target.center.x - x
            bubble.place(x, y)
        }
    }

/** A small triangle under the bubble, pointing down at its button. */
private fun Modifier.bubbleTip(tipX: MutableFloatState, color: Color): Modifier =
    drawWithContent {
        drawContent()
        val half = TipSize.toPx()
        val x = tipX.floatValue.coerceIn(half * 2, size.width - half * 2)
        val tip =
            Path().apply {
                moveTo(x - half, size.height - 1f)
                lineTo(x + half, size.height - 1f)
                lineTo(x, size.height + half)
                close()
            }
        drawPath(tip, color)
    }
