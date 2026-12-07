package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * The part of a sheet the provider fills late (plot, credits): when it grows or shrinks, the buttons
 * under it slide instead of jumping (at once when animations are reduced).
 */
@Composable
fun SheetDetailsColumn(
    spacing: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val resize = if (NpTheme.motion.reduced) Modifier else Modifier.animateContentSize(tween(RESIZE_MS))
    Column(resize, verticalArrangement = Arrangement.spacedBy(spacing), content = content)
}

/**
 * Holds the place of the plot while the provider's sheet is on its way (first opening): grey bars of the
 * plot's exact line height, so the buttons below do not move when the text comes.
 */
@Composable
fun SheetPlotPlaceholder(lines: Int) {
    val style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 13.sp * PLOT_LINE_HEIGHT)
    Column(Modifier.widthIn(max = PlotWidth).fillMaxWidth().clearAndSetSemantics {}) {
        repeat(lines) { line -> PlaceholderLine(style, if (line == lines - 1) LAST_LINE_FRACTION else 1f) }
    }
}

/** Same for « Réalisation » / « Avec »: a label and a line of names. */
@Composable
fun SheetCreditsPlaceholder() {
    Column(
        Modifier.width(CreditWidth).clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        PlaceholderLine(MaterialTheme.typography.labelMedium, CREDIT_LABEL_FRACTION)
        PlaceholderLine(MaterialTheme.typography.bodySmall, 1f)
    }
}

/** A blank line of [style] (so exactly its height) with a rounded bar drawn in its middle. */
@Composable
private fun PlaceholderLine(
    style: TextStyle,
    fraction: Float,
) {
    val color = NpTheme.colors.surface2
    Text(
        " ",
        style = style,
        modifier =
            Modifier.fillMaxWidth(fraction).drawBehind {
                val bar = size.height * BAR_HEIGHT_FRACTION
                drawRoundRect(
                    color,
                    topLeft = Offset(0f, (size.height - bar) / 2),
                    size = Size(size.width, bar),
                    cornerRadius = CornerRadius(bar / 2),
                )
            },
    )
}

private const val RESIZE_MS = 200
private const val LAST_LINE_FRACTION = 0.6f
private const val CREDIT_LABEL_FRACTION = 0.3f
private const val BAR_HEIGHT_FRACTION = 0.6f
