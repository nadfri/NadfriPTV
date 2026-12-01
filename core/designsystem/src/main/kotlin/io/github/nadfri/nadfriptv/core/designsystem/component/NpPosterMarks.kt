package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** A quality on a poster (« 4K », « HD »); [highlighted] draws it in the accent. */
@Immutable
data class NpMark(val text: String, val highlighted: Boolean = false)

/**
 * Top right of a poster: the rating, then the qualities under it (« 4K », « HD »), all chips of one
 * width, only a highlighted one in the accent. Each mark is a single text drawn on its own chip: no
 * extra layer per poster.
 */
@Composable
internal fun RatingAndQualities(
    rating: String?,
    qualities: List<NpMark>,
    modifier: Modifier = Modifier,
) {
    if (qualities.isEmpty()) {
        rating?.let { RatingBadge(it, modifier) }
        return
    }
    // As wide as the widest chip, each chip filling it: « -- » and « FHD » line up.
    Column(
        modifier.width(IntrinsicSize.Max),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
    ) {
        rating?.let { RatingBadge(it, Modifier.fillMaxWidth()) }
        qualities.forEach {
            val color = if (it.highlighted) NpTheme.colors.accent else NpTheme.colors.textPrimary
            PosterChip(it.text, color, MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth())
        }
    }
}

/** Bottom left of a poster: short facts, a language or « 3 saisons ». */
@Composable
internal fun PosterTags(
    tags: List<String>,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
        tags.forEach { PosterChip(it, NpTheme.colors.textPrimary, MaterialTheme.typography.labelSmall) }
    }
}

/** Rating on a dark chip, no icon (validated on the mockup). */
@Composable
private fun RatingBadge(
    rating: String,
    modifier: Modifier = Modifier,
) = PosterChip(rating, NpTheme.colors.textPrimary, MaterialTheme.typography.labelMedium, modifier)

@Composable
private fun PosterChip(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = style.copy(fontWeight = FontWeight.ExtraBold),
        color = color,
        maxLines = 1,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .background(NpTheme.colors.background.copy(alpha = CHIP_ALPHA), NpDimens.SmallShape)
                .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

private const val CHIP_ALPHA = 0.8f
