package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
 * A few mutually exclusive choices in a pill (Xtream / M3U / file). It never scrolls: it is meant
 * for 2 to 4 short labels. The selected tab is filled; the focused one gets the ring.
 * [selectedFocus] lets a screen send the focus to the selected tab (« ▲ » from a grid, for instance).
 */
@Composable
fun NpTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedFocus: FocusRequester? = null,
) {
    Row(
        modifier =
            modifier
                .background(NpTheme.colors.surface1, NpDimens.PillShape)
                .padding(NpDimens.SpaceXs),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            NpTab(label, selected, onClick = { onSelect(index) }, selectedFocus.takeIf { selected })
        }
    }
}

@Composable
private fun NpTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    focus: FocusRequester?,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    Box(
        modifier =
            Modifier
                .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                .zIndex(if (focused) 1f else 0f)
                .scaleFrom(animateFocusScale(focused))
                .npFocusRing(focused, NpDimens.PillShape, colors.accent)
                .background(if (selected) colors.textPrimary else colors.surface1, NpDimens.PillShape)
                .semantics { this.selected = selected }
                .npClickable(interaction, Role.Tab, onClick)
                .height(TabHeight)
                .padding(horizontal = NpDimens.SpaceL + 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.background else colors.textSecondary,
            maxLines = 1,
        )
    }
}

private val TabHeight = 32.dp
