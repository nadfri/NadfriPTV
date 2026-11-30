package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * One episode in a series sheet (or one line of a history): « É4 », its title, a short line
 * (length, where the user stopped) and, while it is under way, a progress bar. Full width, so
 * focus = lighter background + ring.
 *
 * @param watched shows a check instead of the progress.
 */
@Composable
fun NpEpisodeRow(
    number: String?,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
    progress: Float? = null,
    watched: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(EpisodeRowHeight)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .background(if (focused) colors.surface2 else colors.surface1, NpDimens.MediumShape)
                .npClickable(interaction, Role.Button, onClick)
                .padding(horizontal = NpDimens.SpaceL),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number != null) {
            Text(
                number,
                style = MaterialTheme.typography.titleSmall,
                color = colors.accent,
                modifier = Modifier.width(NumberWidth),
            )
        }
        EpisodeTexts(title, meta, progress.takeIf { !watched }, Modifier.weight(1f))
        if (watched) {
            Icon(NpIcons.Check, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun EpisodeTexts(
    title: String,
    meta: String?,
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
            Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1)
        }
        if (progress != null) NpProgressBar(progress, Modifier.fillMaxWidth())
    }
}

private val EpisodeRowHeight = 60.dp
private val NumberWidth = 40.dp
