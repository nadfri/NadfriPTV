package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.animateFocusScale
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.focus.scaleFrom
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * The last card of a row that goes on elsewhere (« Voir tout »): a poster-sized dashed frame with an
 * arrow and [label] inside. It grows and rings on focus like a poster, so the row reads as one.
 */
@Composable
fun NpMoreCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val dash = if (focused) colors.accent else colors.textTertiary
    Column(
        modifier =
            modifier
                .size(NpDimens.PosterWidth, NpDimens.PosterHeight)
                .zIndex(if (focused) 1f else 0f)
                .npClickable(interaction, Role.Button, onClick)
                .scaleFrom(animateFocusScale(focused, NpDimens.CARD_FOCUS_SCALE), BottomCenter)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .background(colors.surface1, NpDimens.MediumShape)
                .drawWithCache {
                    val radius = CornerRadius(Corner.toPx())
                    val stroke = Stroke(DashWidth.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                    onDrawBehind { drawRoundRect(dash, cornerRadius = radius, style = stroke) }
                },
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(40.dp).background(colors.surface2, NpDimens.PillShape), contentAlignment = Alignment.Center) {
            Icon(
                NpIcons.ArrowRight,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

private val BottomCenter = TransformOrigin(0.5f, 1f)
private val DashWidth = 1.5.dp

// The corner of [NpDimens.MediumShape], for the dashes to follow it.
private val Corner = 9.dp
