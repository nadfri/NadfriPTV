package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens

/**
 * The focus ring of a picture: a stroke drawn *outside* the element and flush against it, whose
 * corners follow the element's [cornerRadius] (the ring's radius grows by its width, so both curves
 * stay parallel). Drawn, not laid out, so showing it never moves neighbouring text.
 */
fun Modifier.npFocusRing(
    visible: Boolean,
    cornerRadius: Dp,
    color: Color,
    width: Dp = NpDimens.FocusRingWidth,
): Modifier =
    drawWithContent {
        drawContent()
        if (visible) {
            val stroke = width.toPx()
            val half = stroke / 2
            val radius = cornerRadius.toPx() + half
            drawRoundRect(
                color = color,
                topLeft = Offset(-half, -half),
                size = Size(size.width + stroke, size.height + stroke),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(stroke),
            )
        }
    }
