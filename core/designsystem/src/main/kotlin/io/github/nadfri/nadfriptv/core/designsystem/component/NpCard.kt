package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.animateFocusScale
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.focus.scaleFrom
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * Poster card (film, series). Only the poster grows on focus, from its bottom edge, with the ring
 * around it: the title below never moves and is never covered, and the grid stays still.
 *
 * @param badge optional pill on the poster, e.g. « 3 nouveaux épisodes ».
 * @param progress resume progress in 0..1, shown as a bar at the bottom of the poster.
 * @param rating provider rating already formatted (« 7,4 »), shown top right (SPEC-UX § 9).
 * @param favorite a pink heart top left: the user keeps this title in Favoris.
 * @param format [NpCardFormat.Wide] (16:9) for « Continuer à regarder », posters elsewhere.
 * @param poster the image slot (Coil arrives in plan step 7); empty = neutral surface.
 */
@Composable
fun NpCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badge: String? = null,
    progress: Float? = null,
    rating: String? = null,
    favorite: Boolean = false,
    format: NpCardFormat = NpCardFormat.Poster,
    poster: @Composable BoxScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    Column(
        modifier =
            modifier
                .width(format.width)
                .zIndex(if (focused) 1f else 0f)
                .npClickable(interaction, Role.Button, onClick),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
    ) {
        PosterBox(focused, format, PosterDecor(badge, rating, progress, favorite), poster)
        CardTexts(title = title, subtitle = subtitle)
    }
}

@Composable
private fun PosterBox(
    focused: Boolean,
    format: NpCardFormat,
    decor: PosterDecor,
    poster: @Composable BoxScope.() -> Unit,
) {
    val colors = NpTheme.colors
    Box(
        modifier =
            Modifier
                .size(format.width, format.height)
                .scaleFrom(animateFocusScale(focused, NpDimens.CARD_FOCUS_SCALE), BottomCenter)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .clip(NpDimens.MediumShape)
                .background(colors.surface2),
    ) {
        poster()
        Row(
            Modifier.align(Alignment.TopStart).padding(NpDimens.SpaceS - 2.dp),
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (decor.favorite) NpFavoriteMark()
            decor.badge?.let { NpPill(text = it) }
        }
        decor.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopEnd).padding(NpDimens.SpaceS - 2.dp)) }
        decor.progress?.let { ProgressBar(it, Modifier.align(Alignment.BottomStart)) }
    }
}

private val BottomCenter = TransformOrigin(0.5f, 1f)

/** Shape of a card: a 2:3 poster (films, series) or a 16:9 still (« Continuer à regarder »). */
enum class NpCardFormat(val width: Dp, val height: Dp) {
    Poster(NpDimens.PosterWidth, NpDimens.PosterHeight),
    Wide(NpDimens.WideCardWidth, NpDimens.WideCardHeight),
}

private class PosterDecor(val badge: String?, val rating: String?, val progress: Float?, val favorite: Boolean)

/** Test tag of [NpFavoriteMark]. */
const val NP_FAVORITE_TAG = "npFavorite"

/** The pink heart of a kept title, on a dark disc so it reads on any poster. */
@Composable
fun NpFavoriteMark(modifier: Modifier = Modifier) {
    val colors = NpTheme.colors
    Box(
        modifier
            .testTag(NP_FAVORITE_TAG)
            .size(20.dp)
            .background(colors.background.copy(alpha = 0.8f), NpDimens.PillShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(NpIcons.HeartFilled, contentDescription = null, tint = colors.favorite, modifier = Modifier.size(12.dp))
    }
}


/** Rating on a dark chip, no icon (validated on the mockup). */
@Composable
private fun RatingBadge(
    rating: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = rating,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
        color = NpTheme.colors.textPrimary,
        maxLines = 1,
        modifier =
            modifier
                .background(NpTheme.colors.background.copy(alpha = 0.8f), NpDimens.SmallShape)
                .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

@Composable
private fun CardTexts(
    title: String,
    subtitle: String?,
) {
    val colors = NpTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val colors = NpTheme.colors
    Box(modifier.fillMaxWidth().height(3.dp).background(colors.background.copy(alpha = 0.6f))) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(3.dp).background(colors.accent))
    }
}
