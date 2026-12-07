package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.Inter

/**
 * A subtitle line with no box behind it: white Inter SemiBold over a thin black outline and a soft
 * dark shadow, readable on any picture. The outline is a second copy of the text drawn as a
 * round-joined stroke underneath, so it grows outwards and never thins the letters.
 */
@Composable
internal fun SubtitleText(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
) {
    val outlinePx = with(LocalDensity.current) { size.toPx() } * OUTLINE_RATIO
    val base =
        remember(size) {
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = size,
                lineHeight = size * LINE_HEIGHT,
                textAlign = TextAlign.Center,
            )
        }
    val outline = remember(base, outlinePx) { base.copy(drawStyle = Stroke(outlinePx, join = StrokeJoin.Round)) }
    val fill =
        remember(base, outlinePx) {
            base.copy(
                shadow =
                    Shadow(
                        Color.Black.copy(alpha = SHADOW_ALPHA),
                        Offset(0f, outlinePx * SHADOW_DROP),
                        outlinePx * SHADOW_BLUR,
                    ),
            )
        }
    Box(modifier) {
        // Both copies lay out the same text with the same metrics, so they line up exactly.
        // Only the fill is announced, so TalkBack reads the line once.
        Text(text, style = outline, color = Color.Black, modifier = Modifier.clearAndSetSemantics {})
        Text(text, style = fill, color = Color.White)
    }
}

/** Stroke width as a share of the font size; half of it shows outside each letter: a thin edge. */
private const val OUTLINE_RATIO = 0.1f
private const val LINE_HEIGHT = 1.25f

/** The shadow does the heavy lifting on bright scenes, so it is dark and spread wider than the edge. */
private const val SHADOW_ALPHA = 0.85f
private const val SHADOW_DROP = 1f
private const val SHADOW_BLUR = 2.5f
