package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSmallButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTextDialog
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

/**
 * The title in large type, 42 sp for a movie and 38 sp for a series (which keeps room for its
 * episodes), on one line. A longer title takes a smaller size, then two lines at that size: the room it
 * leaves goes to what is below.
 */
@Composable
fun SheetTitle(
    title: String,
    large: Boolean,
) {
    val steps = if (large) MovieTitleSteps else SeriesTitleSteps
    BoxWithConstraints {
        val measurer = rememberTextMeasurer()
        val width = constraints.maxWidth
        val step =
            remember(title, steps, width, measurer) {
                steps.firstOrNull { step ->
                    val fit = Constraints(maxWidth = width)
                    !measurer
                        .measure(
                            title,
                            titleStyle(step.size),
                            maxLines = step.lines,
                            constraints = fit,
                        ).hasVisualOverflow
                } ?: steps.last()
            }
        Text(
            title,
            style = titleStyle(step.size),
            color = NpTheme.colors.textPrimary,
            maxLines = step.lines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun titleStyle(size: TextUnit) =
    TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        lineHeight = size * TITLE_LINE_HEIGHT,
        letterSpacing = (-0.035).em,
    )

/** One way to set a title: a size and how many lines it may take. */
private data class TitleStep(val size: TextUnit, val lines: Int)

private val MovieTitleSteps = listOf(TitleStep(42.sp, 1), TitleStep(34.sp, 1), TitleStep(34.sp, 2))
private val SeriesTitleSteps = listOf(TitleStep(38.sp, 1), TitleStep(30.sp, 1), TitleStep(30.sp, 2))

/**
 * « 2025 · 2 h 04 · 24 épisodes   [7,4/10] [FR] [4K] »: the facts as plain text between dots, the
 * [highlight] in bold among them, then the rating and badges in boxes that all share one height,
 * shape and padding.
 */
@Composable
fun SheetFacts(
    facts: List<String>,
    rating: Float?,
    badges: List<String> = emptyList(),
    highlight: String? = null,
) {
    val texts = facts + listOfNotNull(highlight)
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL), verticalAlignment = Alignment.CenterVertically) {
        if (texts.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                texts.forEachIndexed { index, text ->
                    if (index > 0) Dot()
                    Fact(text, bold = highlight != null && index == texts.lastIndex)
                }
            }
        }
        if (rating != null || badges.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(BadgeGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                rating?.let { RatingBadge(it) }
                badges.forEach { Badge(it) }
            }
        }
    }
}

@Composable
private fun Fact(text: String, bold: Boolean) {
    val colors = NpTheme.colors
    Text(
        text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
        color = if (bold) colors.textPrimary else colors.textSecondary,
    )
}

@Composable
private fun Dot() {
    Text("·", style = MaterialTheme.typography.titleSmall, color = NpTheme.colors.textTertiary)
}

/** The frame every badge shares, so the rating and « FR », « 4K » line up exactly. */
private fun Modifier.badgeFrame(color: Color): Modifier =
    height(BadgeHeight)
        .border(1.dp, color.copy(alpha = BADGE_BORDER_ALPHA), BadgeShape)
        .padding(horizontal = BadgePadding)

/** « 7,4/10 »: the value in bold, the scale dimmed. */
@Composable
private fun RatingBadge(rating: Float) {
    val colors = NpTheme.colors
    val value = rememberNpRatingFormat().format(rating)
    val description = stringResource(R.string.sheet_rating_description, value)
    Row(
        Modifier
            .clearAndSetSemantics { contentDescription = description }
            .badgeFrame(colors.textPrimary),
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

/** « 4K », « FR »: the same frame as the rating. */
@Composable
private fun Badge(text: String) {
    val colors = NpTheme.colors
    Box(Modifier.badgeFrame(colors.textPrimary), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
        )
    }
}

/**
 * The plot, at a reading width, then [beside] (the credits) on one line with « Voir plus », which only
 * shows when [maxLines] cut the plot and opens it in full in a dialog titled [title].
 */
@Composable
fun SheetPlot(
    plot: String,
    maxLines: Int,
    title: String,
    beside: @Composable RowScope.() -> Unit = {},
) {
    var cut by remember(plot, maxLines) { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
        Text(
            plot,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 13.sp * PLOT_LINE_HEIGHT),
            color = NpTheme.colors.textSecondary,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { cut = it.hasVisualOverflow },
            modifier = Modifier.widthIn(max = PlotWidth),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl), verticalAlignment = Alignment.Bottom) {
            beside()
            if (cut) NpSmallButton(stringResource(R.string.sheet_plot_more), { open = true })
        }
    }
    if (open) {
        NpTextDialog(title, plot, stringResource(R.string.sheet_plot_close), onDismiss = { open = false })
    }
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

private const val TITLE_LINE_HEIGHT = 1.0f
internal const val PLOT_LINE_HEIGHT = 1.5f
private val BadgeHeight = 22.dp
private val BadgePadding = 7.dp
private val BadgeGap = 6.dp
private const val BADGE_BORDER_ALPHA = 0.22f
private val BadgeShape = NpDimens.SmallShape
internal val PlotWidth = 640.dp
internal val CreditWidth = 300.dp
