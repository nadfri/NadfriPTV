package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

private const val FOCUS_ANIMATION_MS = 120

/** Scale of a focusable element. No scale when the user asked for reduced animations. */
fun focusScale(
    focused: Boolean,
    reducedMotion: Boolean,
    scale: Float = NpDimens.FOCUS_SCALE,
): Float = if (focused && !reducedMotion) scale else 1f

/** Animated focus scale, to be read inside [scaleFrom] so a frame never recomposes. */
@Composable
fun animateFocusScale(
    focused: Boolean,
    scale: Float = NpDimens.FOCUS_SCALE,
): State<Float> {
    val reduced = NpTheme.motion.reduced
    return animateFloatAsState(
        targetValue = focusScale(focused, reduced, scale),
        animationSpec = if (reduced) snap() else tween(FOCUS_ANIMATION_MS),
        label = "npFocusScale",
    )
}

/** Applies a scale in the draw phase only (no relayout, no recomposition per frame). */
fun Modifier.scaleFrom(
    scale: State<Float>,
    origin: TransformOrigin = TransformOrigin.Center,
): Modifier =
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        transformOrigin = origin
    }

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
