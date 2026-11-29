package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.animateFocusScale
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.focus.scaleFrom
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * Poster card (film, series). The whole card scales on focus, the ring surrounds the poster only,
 * so the title below is never covered (fix validated on the mockup).
 *
 * @param badge optional pill on the poster, e.g. « 3 nouveaux épisodes ».
 * @param progress resume progress in 0..1, shown as a bar at the bottom of the poster.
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
    poster: @Composable BoxScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    Column(
        modifier =
            modifier
                .width(NpDimens.PosterWidth)
                .zIndex(if (focused) 1f else 0f)
                .scaleFrom(animateFocusScale(focused))
                .npClickable(interaction, Role.Button, onClick),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
    ) {
        PosterBox(focused = focused, badge = badge, progress = progress, poster = poster)
        CardTexts(title = title, subtitle = subtitle)
    }
}

@Composable
private fun PosterBox(
    focused: Boolean,
    badge: String?,
    progress: Float?,
    poster: @Composable BoxScope.() -> Unit,
) {
    val colors = NpTheme.colors
    Box(
        modifier =
            Modifier
                .size(NpDimens.PosterWidth, NpDimens.PosterHeight)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .clip(NpDimens.MediumShape)
                .background(colors.surface2),
    ) {
        poster()
        if (badge != null) {
            NpPill(text = badge, modifier = Modifier.align(Alignment.TopStart).padding(NpDimens.SpaceS))
        }
        if (progress != null) {
            ProgressBar(progress, Modifier.align(Alignment.BottomStart))
        }
    }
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
