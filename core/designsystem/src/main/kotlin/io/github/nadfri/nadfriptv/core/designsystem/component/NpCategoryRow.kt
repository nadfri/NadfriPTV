package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * One entry of a category column (live, guide, films, series). The selected one is tinted with the
 * accent; the focused one gets the ring. Rows never scale: they fill the column.
 */
@Composable
fun NpCategoryRow(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: String? = null,
    /** Shows [count] in a pill, filled with the accent once selected (« 8 ép. » in a series sheet). */
    countPill: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val container =
        when {
            focused -> colors.surface2
            selected -> colors.accentContainer
            else -> colors.background.copy(alpha = 0f)
        }
    val content = if (selected) colors.accent else colors.textSecondary
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(NpDimens.RowHeight)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .background(container, NpDimens.MediumShape)
                .semantics { this.selected = selected }
                .npClickable(interaction, Role.Tab, onClick)
                .padding(horizontal = NpDimens.SpaceM),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            color = if (focused) colors.textPrimary else content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (count != null) Count(count, selected, countPill)
    }
}

@Composable
private fun Count(
    count: String,
    selected: Boolean,
    pill: Boolean,
) {
    val colors = NpTheme.colors
    if (pill) {
        CountPill(count, selected)
    } else {
        val tint = if (selected) colors.accent else colors.textTertiary
        Text(count, style = MaterialTheme.typography.bodySmall, color = tint)
    }
}

@Composable
private fun CountPill(
    count: String,
    selected: Boolean,
) {
    val colors = NpTheme.colors
    Text(
        count,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) colors.onAccent else colors.textSecondary,
        maxLines = 1,
        modifier =
            Modifier
                .background(if (selected) colors.accent else colors.surface2, NpDimens.PillShape)
                .padding(horizontal = NpDimens.SpaceS, vertical = 1.dp),
    )
}
