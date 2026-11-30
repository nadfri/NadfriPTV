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
import androidx.compose.ui.platform.testTag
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
 * One channel in the live list. Full-width rows do not scale (they would overflow the column):
 * focus = lighter background + ring.
 *
 * @param program the programme on air, with its [progress] in 0..1.
 * @param playing true for the channel currently in the preview.
 * @param favorite a pink heart after the name: the user keeps this channel in Favoris.
 * @param onLongClick holding OK, to add the channel to Favoris or take it out.
 */
@Composable
fun NpChannelRow(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    number: String? = null,
    program: String? = null,
    progress: Float? = null,
    playing: Boolean = false,
    favorite: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    logo: @Composable BoxScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val container =
        when {
            focused -> colors.surface2
            playing -> colors.accentContainer
            else -> colors.background.copy(alpha = 0f)
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(NpDimens.ChannelRowHeight)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .background(container, NpDimens.MediumShape)
                .npClickable(interaction, Role.Button, onClick, onLongClick)
                .padding(horizontal = NpDimens.SpaceM),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = number.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = if (playing) colors.accent else colors.textTertiary,
            modifier = Modifier.width(24.dp),
        )
        Box(
            Modifier
                .size(40.dp, 28.dp)
                .clip(NpDimens.SmallShape)
                .background(if (focused) colors.surface1 else colors.surface2),
            content = logo,
        )
        ChannelTexts(name, favorite, program, progress, Modifier.weight(1f))
    }
}

@Composable
private fun ChannelTexts(
    name: String,
    favorite: Boolean,
    program: String?,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val colors = NpTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (favorite) {
                Icon(
                    NpIcons.HeartFilled,
                    contentDescription = null,
                    tint = colors.favorite,
                    modifier = Modifier.testTag(NP_FAVORITE_TAG).size(12.dp),
                )
            }
        }
        if (program != null) {
            Text(
                program,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (progress != null) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.surface2)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.dp).background(colors.accent))
            }
        }
    }
}
