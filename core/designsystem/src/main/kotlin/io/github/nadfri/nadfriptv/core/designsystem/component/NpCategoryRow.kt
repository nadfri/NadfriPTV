package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
 * One entry of a category column (live, guide, films, series). The selected one is tinted with the
 * accent; the focused one gets the ring. Rows never scale: they fill the column. A name too long for
 * one line ends with « … », and scrolls in full while focused (unless animations are reduced).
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
    /** A dot of the accent after [name], read out as this text: « Nouveaux épisodes » on a season. */
    dot: String? = null,
    favorite: Boolean = false,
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
        Name(name, if (focused) colors.textPrimary else content, focused, dot, favorite, Modifier.weight(1f))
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

@Composable
private fun Name(
    name: String,
    color: Color,
    focused: Boolean,
    dot: String?,
    favorite: Boolean,
    modifier: Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val scrolls = focused && !NpTheme.motion.reduced
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            color = color,
            maxLines = 1,
            overflow = if (scrolls) TextOverflow.Clip else TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .then(if (scrolls) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
        )
        if (favorite) {
            Icon(
                NpIcons.HeartFilled,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp),
            )
        }
        if (dot != null) Dot(dot)
    }
}

@Composable
private fun Dot(description: String) {
    Box(
        Modifier
            .size(DotSize)
            .background(NpTheme.colors.accent, CircleShape)
            .semantics { contentDescription = description },
    )
}

private val DotSize = 8.dp
