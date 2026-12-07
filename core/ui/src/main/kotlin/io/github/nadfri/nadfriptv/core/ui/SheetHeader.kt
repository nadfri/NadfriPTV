package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.SpaceGrotesk

/*
 * The top of a sheet, as in the mockup (FicheFilm, Serie): a small capital line, the title in
 * large type, the facts with the rating and badges, the plot, then the credits in columns.
 * Mockup sizes in px / 2.
 */

/** « FILM · ACTION, SCIENCE-FICTION ». */
@Composable
fun SheetKind(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.08.em),
        color = NpTheme.colors.textTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The title in large type: 48 sp for a movie, 38 sp for a series, which keeps room for its episodes. */
@Composable
fun SheetTitle(
    title: String,
    large: Boolean,
) {
    val size = if (large) 48.sp else 38.sp
    Text(
        title,
        style =
            TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = size,
                lineHeight = size * TITLE_LINE_HEIGHT,
                letterSpacing = (-0.035).em,
            ),
        color = NpTheme.colors.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** « 2025 · 2 h 04 · [7,4/10] [FR] [4K] »: what is known, in that order. */
@Composable
fun SheetFacts(
    facts: List<String>,
    rating: Float?,
    badges: List<String> = emptyList(),
    highlight: String? = null,
) {
    val colors = NpTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS), verticalAlignment = Alignment.CenterVertically) {
        facts.forEachIndexed { index, fact ->
            if (index > 0) Dot()
            Text(
                fact,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal),
                color = colors.textSecondary,
            )
        }
        if (highlight != null) {
            if (facts.isNotEmpty()) Dot()
            Text(
                highlight,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                modifier =
                    Modifier
                        .background(colors.surface2, NpDimens.PillShape)
                        .padding(horizontal = NpDimens.SpaceS + 2.dp, vertical = 1.dp),
            )
        }
        if (rating != null) {
            if (facts.isNotEmpty()) Dot()
            RatingBadge(rating)
        }
        badges.forEach { Badge(it) }
    }
}

@Composable
private fun Dot() {
    Text("·", style = MaterialTheme.typography.titleSmall, color = NpTheme.colors.textTertiary)
}

/** « 7,4/10 » in a dark box with a thin outline. */
@Composable
private fun RatingBadge(rating: Float) {
    val colors = NpTheme.colors
    val value = rememberNpRatingFormat().format(rating)
    val description = stringResource(R.string.sheet_rating_description, value)
    Row(
        Modifier
            .clearAndSetSemantics { contentDescription = description }
            .height(BadgeHeight)
            .background(colors.background.copy(alpha = 0.8f), BadgeShape)
            .border(1.dp, colors.textPrimary.copy(alpha = 0.2f), BadgeShape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = colors.textPrimary,
        )
        Text(
            stringResource(R.string.sheet_rating_total),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textTertiary,
        )
    }
}

/** « 4K », « FR »: outlined, like the mockup's quality badges. */
@Composable
private fun Badge(text: String) {
    val colors = NpTheme.colors
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = colors.textSecondary,
        modifier =
            Modifier
                .border(1.dp, colors.textPrimary.copy(alpha = 0.35f), BadgeShape)
                .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** The plot, at a reading width (the mockup stops it at 450 dp). */
@Composable
fun SheetPlot(
    plot: String,
    maxLines: Int,
) {
    Text(
        plot,
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 13.sp * PLOT_LINE_HEIGHT),
        color = NpTheme.colors.textSecondary,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = PlotWidth),
    )
}

/** « Réalisation » and « Avec » side by side, the label above the names. */
@Composable
fun SheetCredits(credits: List<Pair<String, String>>) {
    if (credits.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl)) {
        credits.forEach { (label, names) ->
            Column(Modifier.widthIn(max = CreditWidth), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = NpTheme.colors.textTertiary)
                Text(
                    names,
                    style = MaterialTheme.typography.bodySmall,
                    color = NpTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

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
private const val TITLE_LINE_HEIGHT = 1.0f
private const val PLOT_LINE_HEIGHT = 1.5f
private val BadgeHeight = 20.dp
private val BadgeShape = NpDimens.SmallShape
private val PlotWidth = 450.dp
private val CreditWidth = 300.dp
