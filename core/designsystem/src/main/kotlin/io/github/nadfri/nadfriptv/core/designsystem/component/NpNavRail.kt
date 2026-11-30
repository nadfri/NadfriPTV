package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** One destination of the main navigation. [id] is stable (used as key), [label] is already translated. */
@Immutable
data class NpNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Screen frame with the navigation rail on the left, always open: the content sits beside it and
 * nothing slides, dims or re-measures when the focus enters or leaves the rail.
 */
@Composable
fun NpNavigationScaffold(
    items: List<NpNavItem>,
    selectedId: String,
    onSelect: (NpNavItem) -> Unit,
    appName: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // No background of its own: the app paints it once behind every screen.
    Row(modifier.fillMaxSize()) {
        NpNavRail(items, selectedId, onSelect, appName)
        Box(Modifier.weight(1f).fillMaxHeight()) { content() }
    }
}

/** Left navigation rail with icons and labels. Entering it always lands on the current destination. */
@Composable
fun NpNavRail(
    items: List<NpNavItem>,
    selectedId: String,
    onSelect: (NpNavItem) -> Unit,
    appName: String,
    modifier: Modifier = Modifier,
) {
    val selectedRequester = remember { FocusRequester() }
    Column(
        modifier =
            modifier
                .width(NpDimens.NavRailWidth)
                .fillMaxHeight()
                .background(NpTheme.colors.surface1)
                .focusRestorer(selectedRequester)
                .focusGroup()
                .padding(horizontal = NpDimens.SpaceM - 2.dp, vertical = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
    ) {
        RailLogo(appName = appName)
        Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                RailItem(
                    item = item,
                    selected = isSelected,
                    onClick = { onSelect(item) },
                    modifier = if (isSelected) Modifier.focusRequester(selectedRequester) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun RailLogo(appName: String) {
    val colors = NpTheme.colors
    Row(
        modifier = Modifier.height(NpDimens.NavItemHeight).padding(start = NpDimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).background(colors.accent, NpDimens.SmallShape), contentAlignment = Alignment.Center) {
            Icon(NpIcons.Play, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
        }
        Text(appName, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, maxLines = 1)
    }
}

@Composable
private fun RailItem(
    item: NpNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val container =
        when {
            focused -> colors.accent
            selected -> colors.accentContainer
            else -> colors.background.copy(alpha = 0f)
        }
    val content =
        when {
            focused -> colors.onAccent
            selected -> colors.accent
            else -> colors.textSecondary
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(NpDimens.NavItemHeight)
                .background(container, NpDimens.MediumShape)
                .semantics {
                    this.selected = selected
                    contentDescription = item.label
                }.npClickable(interaction, Role.Tab, onClick)
                .padding(horizontal = NpDimens.SpaceS),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM - 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(item.icon, contentDescription = null, tint = content, modifier = Modifier.size(NpDimens.IconSize))
        Text(item.label, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 1)
    }
}
