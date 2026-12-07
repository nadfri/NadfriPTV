package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** When a programme airs, relative to now: past ones are dimmed, the live one is lighter. */
enum class NpAiring { Past, Live, Upcoming }

/**
 * One programme in the TV guide grid. Its width (set by the caller from the time span) can be
 * small: the title is cut rather than wrapped, the time hidden when there is no room.
 */
@Composable
fun NpGuideCell(
    title: String,
    time: String,
    airing: NpAiring,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val container =
        when {
            focused -> colors.surface2
            airing == NpAiring.Live -> colors.surface1
            else -> colors.background
        }
    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .npFocusRing(focused, NpDimens.SmallRadius, colors.accent)
                .background(container, NpDimens.SmallShape)
                .npClickable(interaction, Role.Button, onClick)
                .padding(horizontal = NpDimens.SpaceS, vertical = NpDimens.SpaceXs),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (airing == NpAiring.Past && !focused) colors.textTertiary else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            time,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}
