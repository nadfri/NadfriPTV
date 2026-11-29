package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** How dark the content gets behind the open rail (share of the background colour drawn over it). */
private const val RAIL_SCRIM_ALPHA = 0.72f

/** One destination of the main navigation. [id] is stable (used as key), [label] is already translated. */
@Immutable
data class NpNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * Screen frame with the navigation rail. The content is laid out once, next to the *collapsed* rail;
 * the expanded rail slides over it, so taking the focus never re-measures the screen (cheap on old TVs).
 * Meanwhile the content is dimmed: text cut by the rail edge must not look like a layout bug.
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
    var railExpanded by remember { mutableStateOf(false) }
    val scrimColor = NpTheme.colors.background
    val scrimAlpha by animateFloatAsState(
        targetValue = if (railExpanded) RAIL_SCRIM_ALPHA else 0f,
        animationSpec = if (NpTheme.motion.reduced) snap() else tween(),
        label = "npNavRailScrim",
    )
    Box(modifier.fillMaxSize().background(NpTheme.colors.background)) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = NpDimens.NavRailCollapsed)
                // Read in the draw phase only: animating the dim never recomposes the content.
                .drawWithContent {
                    drawContent()
                    if (scrimAlpha > 0f) drawRect(scrimColor.copy(alpha = scrimAlpha))
                },
        ) { content() }
        NpNavRail(items, selectedId, onSelect, appName, Modifier.zIndex(1f), onExpandedChange = { railExpanded = it })
    }
}

/**
 * Left navigation rail. Collapsed (icons only) while the content has the focus, expanded with labels as
 * soon as the focus enters it. Entering the rail always lands on the current destination.
 */
@Composable
fun NpNavRail(
    items: List<NpNavItem>,
    selectedId: String,
    onSelect: (NpNavItem) -> Unit,
    appName: String,
    modifier: Modifier = Modifier,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedRequester = remember { FocusRequester() }
    val colors = NpTheme.colors
    val width by animateDpAsState(
        targetValue = if (expanded) NpDimens.NavRailExpanded else NpDimens.NavRailCollapsed,
        animationSpec = if (NpTheme.motion.reduced) snap() else tween(),
        label = "npNavRailWidth",
    )
    Column(
        modifier =
            modifier
                .width(width)
                .fillMaxHeight()
                .background(if (expanded) colors.surface1 else colors.background)
                .onFocusChanged {
                    if (expanded != it.hasFocus) {
                        expanded = it.hasFocus
                        onExpandedChange(it.hasFocus)
                    }
                }.focusRestorer(selectedRequester)
                .focusGroup()
                .padding(horizontal = NpDimens.SpaceM - 2.dp, vertical = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
    ) {
        RailLogo(appName = appName, expanded = expanded)
        Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                RailItem(
                    item = item,
                    selected = isSelected,
                    expanded = expanded,
                    onClick = { onSelect(item) },
                    modifier = if (isSelected) Modifier.focusRequester(selectedRequester) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun RailLogo(
    appName: String,
    expanded: Boolean,
) {
    val colors = NpTheme.colors
    Row(
        modifier = Modifier.height(NpDimens.NavItemHeight).padding(start = NpDimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).background(colors.accent, NpDimens.SmallShape), contentAlignment = Alignment.Center) {
            Icon(NpIcons.Play, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
        }
        if (expanded) {
            Text(appName, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun RailItem(
    item: NpNavItem,
    selected: Boolean,
    expanded: Boolean,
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
        if (expanded) {
            Text(item.label, style = MaterialTheme.typography.titleSmall, color = content, maxLines = 1)
        }
    }
}
