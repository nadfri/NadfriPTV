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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** The picture on the left of an episode: its still, or its number when the provider has none. */
@Immutable
data class NpEpisodeThumb(
    val number: String,
    val imageUrl: String? = null,
    /** The episode the main button plays: its number stands out in the accent colour. */
    val current: Boolean = false,
)

/**
 * One episode in a series sheet (or one line of a history): a still with the number in a pill, its
 * title, a short line (length, where the user stopped) and the start of its summary. Full width, so
 * focus = lighter background + ring, nothing that moves the list.
 *
 * @param thumb null for a line without picture (history).
 * @param watched shows a check instead of the progress.
 */
@Composable
fun NpEpisodeRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumb: NpEpisodeThumb? = null,
    meta: String? = null,
    plot: String? = null,
    progress: Float? = null,
    watched: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val shownProgress = progress.takeIf { !watched }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = if (thumb != null) ThumbRowHeight else EpisodeRowHeight)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .background(if (focused) colors.surface2 else colors.surface1, NpDimens.MediumShape)
                .npClickable(interaction, Role.Button, onClick)
                .padding(if (thumb != null) NpDimens.SpaceS else NpDimens.SpaceL),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (thumb != null) EpisodeThumb(thumb, shownProgress, watched)
        EpisodeTexts(title, meta, plot, shownProgress.takeIf { thumb == null }, Modifier.weight(1f))
        if (watched && thumb == null) {
            Icon(NpIcons.Check, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EpisodeThumb(
    thumb: NpEpisodeThumb,
    progress: Float?,
    watched: Boolean,
) {
    val colors = NpTheme.colors
    Box(
        Modifier
            .size(ThumbWidth, ThumbHeight)
            .clip(NpDimens.SmallShape)
            .background(colors.surface2),
    ) {
        if (thumb.imageUrl.isNullOrBlank()) {
            Text(
                thumb.number,
                style = MaterialTheme.typography.headlineMedium,
                color = if (thumb.current) colors.accent else colors.textTertiary,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            NpRemoteImage(thumb.imageUrl, ThumbWidth, ThumbHeight)
            NumberPill(thumb)
        }
        if (watched) WatchedMark()
        if (progress != null) {
            NpProgressBar(progress, Modifier.align(Alignment.BottomStart).height(3.dp))
        }
    }
}

@Composable
private fun BoxScope.NumberPill(thumb: NpEpisodeThumb) {
    val colors = NpTheme.colors
    Text(
        thumb.number,
        style = MaterialTheme.typography.labelMedium,
        color = if (thumb.current) colors.onAccent else colors.textPrimary,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier =
            Modifier
                .align(Alignment.TopStart)
                .padding(NpDimens.SpaceXs + 2.dp)
                .background(
                    if (thumb.current) colors.accent else colors.background.copy(alpha = OVER_IMAGE_ALPHA),
                    NpDimens.PillShape,
                ).sizeIn(minWidth = PillMinWidth)
                .padding(horizontal = NpDimens.SpaceS, vertical = 1.dp),
    )
}

@Composable
private fun BoxScope.WatchedMark() {
    val colors = NpTheme.colors
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .padding(NpDimens.SpaceXs + 2.dp)
            .size(18.dp)
            .background(colors.background.copy(alpha = OVER_IMAGE_ALPHA), NpDimens.PillShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(NpIcons.Check, contentDescription = null, tint = colors.success, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun EpisodeTexts(
    title: String,
    meta: String?,
    plot: String?,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val colors = NpTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (meta != null) {
            Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary, maxLines = 1)
        }
        if (!plot.isNullOrBlank()) {
            Text(
                plot,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = PLOT_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (progress != null) NpProgressBar(progress, Modifier.fillMaxWidth())
    }
}

private const val OVER_IMAGE_ALPHA = 0.85f
private const val PLOT_LINES = 3
private val EpisodeRowHeight = 60.dp
private val ThumbRowHeight = 88.dp
private val ThumbWidth = 128.dp
private val ThumbHeight = 72.dp
private val PillMinWidth = 22.dp
