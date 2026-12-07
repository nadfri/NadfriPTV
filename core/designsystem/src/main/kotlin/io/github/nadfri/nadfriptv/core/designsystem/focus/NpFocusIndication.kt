package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens

/**
 * The focus ring: a stroke drawn *outside* the element, [gap] away from it, following its [shape].
 * Drawn, not laid out, so showing it never moves neighbouring text.
 */
fun Modifier.npFocusRing(
    visible: Boolean,
    shape: Shape,
    color: Color,
    width: Dp = NpDimens.FocusRingWidth,
    gap: Dp = NpDimens.FocusRingGap,
): Modifier =
    drawWithContent {
        drawContent()
        if (visible) {
            val inset = (gap + width / 2).toPx()
            val outline =
                shape.createOutline(
                    Size(size.width + inset * 2, size.height + inset * 2),
                    layoutDirection,
                    this,
                )
            translate(-inset, -inset) {
                drawOutline(outline, color, style = Stroke(width.toPx()))
            }
        }
    }
