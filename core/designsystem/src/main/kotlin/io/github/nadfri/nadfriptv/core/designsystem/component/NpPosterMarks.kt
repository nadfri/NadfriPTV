package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * Top right of a poster: the rating, then the qualities under it (« 4K », « HD »)
 * in the accent. Each mark is a single text drawn on its own chip: no extra layer per poster.
 */
@Composable
internal fun RatingAndQualities(
    rating: String?,
    qualities: List<String>,
    modifier: Modifier = Modifier,
) {
    if (qualities.isEmpty()) {
        rating?.let { RatingBadge(it, modifier) }
        return
    }
    Column(
        modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
    ) {
        rating?.let { RatingBadge(it) }
        // Same chip and size as the rating, only the colour says it is a quality.
        qualities.forEach { PosterChip(it, NpTheme.colors.accent, MaterialTheme.typography.labelMedium) }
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
        modifier =
            modifier
                .background(NpTheme.colors.background.copy(alpha = CHIP_ALPHA), NpDimens.SmallShape)
                .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

private const val CHIP_ALPHA = 0.8f
