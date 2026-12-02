package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** A quality on a poster (« 4K », « HD »); [highlighted] draws it in the accent. */
@Immutable
data class NpMark(val text: String, val highlighted: Boolean = false)

/**
 * Measures the marks of every poster. They repeat from one poster to the next (« -- », « FHD », « EN »),
 * so one measurer and its cache serve a whole grid. Provided by `NpTheme`.
 */
val LocalNpMarkMeasurer = staticCompositionLocalOf<TextMeasurer?> { null }

/** How many mark texts the shared measurer keeps: a grid shows a few dozen different ones. */
internal const val MARK_CACHE_SIZE = 64

/**
 * The marks of a poster, drawn on one node over it: top right the rating then the qualities under it
 * (« 4K », « HD »), all chips of one width, only a highlighted one in the accent; bottom left the tags
 * (a language, « 3 saisons »). A grid composes 15 posters at once on a category change: one node each
 * instead of a text node per chip keeps that frame short on a weak box.
 */
@Composable
internal fun PosterMarks(
    rating: String?,
    qualities: List<NpMark>,
    tags: List<String>,
    modifier: Modifier = Modifier,
) {
    if (rating == null && qualities.isEmpty() && tags.isEmpty()) return
    val measurer = LocalNpMarkMeasurer.current ?: rememberTextMeasurer(MARK_CACHE_SIZE)
    val style = markStyle()
    val colors = NpTheme.colors
    val ink = MarkInk(colors.textPrimary, colors.accent, colors.background.copy(alpha = CHIP_ALPHA))
    Spacer(
        modifier
            .semantics { set(SemanticsProperties.Text, markTexts(rating, qualities, tags).map(::AnnotatedString)) }
            .drawWithCache {
                val column = listOfNotNull(rating?.let { NpMark(it) }) + qualities
                val columnTexts = column.map { measurer.measure(it.text, style, maxLines = 1) }
                val tagTexts = tags.map { measurer.measure(it, style, maxLines = 1) }
                val geometry =
                    PosterMarksGeometry.of(
                        size,
                        columnTexts.map(::sizeOf),
                        tagTexts.map(::sizeOf),
                        spacing(),
                    )
                val corner = CornerRadius(ChipCorner.toPx())
                onDrawBehind {
                    geometry.column.forEachIndexed { i, placed ->
                        chip(placed, columnTexts[i], if (column[i].highlighted) ink.accent else ink.text, ink, corner)
                    }
                    geometry.tags.forEachIndexed { i, placed -> chip(placed, tagTexts[i], ink.text, ink, corner) }
                }
            },
    )
}

/** Height the tags take above the bottom of a poster, so a pill over them starts higher. */
@Composable
internal fun tagsRoom(tags: List<String>): Float {
    val measurer = LocalNpMarkMeasurer.current ?: rememberTextMeasurer(MARK_CACHE_SIZE)
    val style = markStyle()
    val texts = tags.map { sizeOf(measurer.measure(it, style, maxLines = 1)) }
    return with(LocalDensity.current) {
        PosterMarksGeometry.of(Size.Zero, emptyList(), texts, spacing()).tagsRoom
    }
}

@Composable
private fun markStyle(): TextStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)

private fun markTexts(
    rating: String?,
    qualities: List<NpMark>,
    tags: List<String>,
) = listOfNotNull(rating) + qualities.map { it.text } + tags

private fun sizeOf(text: TextLayoutResult) = Size(text.size.width.toFloat(), text.size.height.toFloat())

private fun Density.spacing() =
    MarkSpacing(
        inset = MarkInset.toPx(),
        bottom = NpDimens.SpaceS.toPx(),
        gap = NpDimens.SpaceXs.toPx(),
        padX = 5.dp.toPx(),
        padY = 2.dp.toPx(),
    )

private class MarkInk(val text: Color, val accent: Color, val chip: Color)

private fun DrawScope.chip(
    placed: PlacedMark,
    text: TextLayoutResult,
    color: Color,
    ink: MarkInk,
    corner: CornerRadius,
) {
    drawRoundRect(ink.chip, placed.chip.topLeft, placed.chip.size, corner)
    drawText(text, color, placed.text)
}

/** From the top and side edges of a poster to its marks. */
internal val MarkInset = NpDimens.SpaceS - 2.dp
private val ChipCorner = 6.dp
private const val CHIP_ALPHA = 0.8f
