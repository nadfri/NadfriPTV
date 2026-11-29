package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * Thin progress bar. [fraction] null means « in progress, total unknown »: a short segment sweeps
 * the track (or stays put when animations are reduced). Drawn on a canvas: no layout per frame.
 */
@Composable
fun NpProgressBar(
    fraction: Float?,
    modifier: Modifier = Modifier,
    color: Color = NpTheme.colors.accent,
) {
    val track = NpTheme.colors.surface2
    val sweep = if (fraction == null && !NpTheme.motion.reduced) rememberSweep() else null
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(4.dp)
                .semantics {
                    progressBarRangeInfo =
                        fraction?.let { ProgressBarRangeInfo(it, 0f..1f) } ?: ProgressBarRangeInfo.Indeterminate
                },
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        if (fraction != null) {
            drawRoundRect(
                color,
                size = Size(size.width * fraction.coerceIn(0f, 1f), size.height),
                cornerRadius = radius,
            )
        } else {
            drawSegment(color, position = sweep?.value ?: REDUCED_POSITION, radius = radius)
        }
    }
}

@Composable
private fun rememberSweep(): State<Float> =
    rememberInfiniteTransition(label = "progress")
        .animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SWEEP_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "sweep",
        )

/** The moving segment of an indeterminate bar, [position] from 0 (off the left) to 1 (off the right). */
private fun DrawScope.drawSegment(
    color: Color,
    position: Float,
    radius: CornerRadius,
) {
    val segment = size.width * SEGMENT
    val start = (size.width + segment) * position - segment
    val left = start.coerceAtLeast(0f)
    val right = (start + segment).coerceAtMost(size.width)
    if (right > left) {
        drawRoundRect(color, topLeft = Offset(left, 0f), size = Size(right - left, size.height), cornerRadius = radius)
    }
}

private const val SWEEP_MS = 1_400
private const val SEGMENT = 0.3f
private const val REDUCED_POSITION = 0.5f
