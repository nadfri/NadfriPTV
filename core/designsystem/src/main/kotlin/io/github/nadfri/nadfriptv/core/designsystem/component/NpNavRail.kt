package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** Opening and closing the rail: quick, and instant with « animations réduites ». */
private const val RAIL_ANIMATION_MS = 120

/** One destination of the main navigation. [id] is stable (used as key), [label] is already translated. */
@Immutable
data class NpNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
internal fun <T> railAnimation(): AnimationSpec<T> =
    if (NpTheme.motion.reduced) snap() else tween(RAIL_ANIMATION_MS, easing = FastOutSlowInEasing)

/**
 * Left navigation rail: icons only, opened with the labels while it has the focus. Entering it always
 * lands on the current destination, even after the focus went down the list and left without OK.
 */
@Composable
fun NpNavRail(
    items: List<NpNavItem>,
    selectedId: String,
    onSelect: (NpNavItem) -> Unit,
    appName: String,
    modifier: Modifier = Modifier,
    onOpenChange: (Boolean) -> Unit = {},
    selectedRequester: FocusRequester = remember { FocusRequester() },
) {
    val openChange by rememberUpdatedState(onOpenChange)
    val opening = remember { RailOpening { openChange(it) } }
    val open = opening.open
    val width by animateDpAsState(
        if (open) NpDimens.NavRailExpanded else NpDimens.NavRailCollapsed,
        railAnimation(),
        label = "npRailWidth",
    )
    val labels by animateFloatAsState(if (open) 1f else 0f, railAnimation(), label = "npRailLabels")
    val labelAlpha = remember { { labels } }
    Column(
        modifier =
            modifier
                .width(width)
                .fillMaxHeight()
                .background(NpTheme.colors.surface1)
                .onFocusChanged { opening.onFocus(it.hasFocus) }
                .onPreviewKeyEvent { opening.onKey(it.key, it.type) }
                .focusProperties { onEnter = { selectedRequester.requestFocus() } }
                .focusGroup()
                .padding(horizontal = RailPadding, vertical = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
    ) {
        RailLogo(appName = appName, labelAlpha = labelAlpha)
        RailItems(
            items,
            selectedId,
            onSelect = {
                opening.onSelected()
                onSelect(it)
            },
            selectedRequester,
            labelAlpha,
        )
    }
}

@Composable
private fun RailItems(
    items: List<NpNavItem>,
    selectedId: String,
    onSelect: (NpNavItem) -> Unit,
    selectedRequester: FocusRequester,
    labelAlpha: () -> Float,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
        items.forEach { item ->
            val isSelected = item.id == selectedId
            RailItem(
                item = item,
                selected = isSelected,
                onClick = { onSelect(item) },
                labelAlpha = labelAlpha,
                modifier = if (isSelected) Modifier.focusRequester(selectedRequester) else Modifier,
            )
        }
    }
}

/**
 * Open while the rail has the focus. OK closes it at once, though it keeps the focus until the new
 * screen takes it; moving again in it opens it again.
 */
private class RailOpening(private val onOpenChange: (Boolean) -> Unit) {
    var open by mutableStateOf(false)
        private set
    private var dismissed = false

    fun onFocus(hasFocus: Boolean) {
        if (!hasFocus) dismissed = false
        show(hasFocus && !dismissed)
    }

    /** Never consumes the key: it only reopens the rail. */
    fun onKey(key: Key, type: KeyEventType): Boolean {
        if (dismissed && type == KeyEventType.KeyDown && key in Moves) {
            dismissed = false
            show(true)
        }
        return false
    }

    fun onSelected() {
        dismissed = true
        show(false)
    }

    private fun show(visible: Boolean) {
        if (open != visible) {
            open = visible
            onOpenChange(visible)
        }
    }

    private companion object {
        val Moves = setOf(Key.DirectionUp, Key.DirectionDown)
    }
}

/** (52 − 32) / 2: the icons sit in the middle of the closed rail. */
private val RailPadding: Dp = 10.dp

/**
 * Labels laid out at full width, clipped, and faded with the rail (read in the draw phase): measured
 * once, never re-measured or recomposed at each frame of the opening.
 */
private val Unclipped = Modifier.wrapContentWidth(Alignment.Start, unbounded = true)

@Composable
private fun RailLogo(appName: String, labelAlpha: () -> Float) {
    val colors = NpTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(
                    NpDimens.NavItemHeight,
                ).clipToBounds()
                .padding(start = NpDimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).background(colors.accent, NpDimens.SmallShape), contentAlignment = Alignment.Center) {
            Icon(NpIcons.Play, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
        }
        Text(
            appName,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Unclipped.graphicsLayer { alpha = labelAlpha() },
        )
    }
}

@Composable
private fun RailItem(
    item: NpNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    labelAlpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val (container, content) = itemColors(focused, selected)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(NpDimens.NavItemHeight)
                .clip(NpDimens.MediumShape)
                .background(container)
                .semantics {
                    this.selected = selected
                    contentDescription = item.label
                }.npClickable(interaction, Role.Tab, onClick)
                .padding(horizontal = NpDimens.SpaceS),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM - 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(item.icon, contentDescription = null, tint = content, modifier = Modifier.size(NpDimens.IconSize))
        Text(
            item.label,
            style = MaterialTheme.typography.titleSmall,
            color = content,
            maxLines = 1,
            softWrap = false,
            modifier = Unclipped.graphicsLayer { alpha = labelAlpha() },
        )
    }
}

@Composable
private fun itemColors(focused: Boolean, selected: Boolean): Pair<Color, Color> {
    val colors = NpTheme.colors
    return when {
        focused -> colors.accent to colors.onAccent
        selected -> colors.accentContainer to colors.accent
        else -> Color.Transparent to colors.textSecondary
    }
}
