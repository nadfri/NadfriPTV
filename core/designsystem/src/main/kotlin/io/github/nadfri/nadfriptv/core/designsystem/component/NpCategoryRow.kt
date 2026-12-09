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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.choiceColors
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npControlFill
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
    /** Drawn before [name]: the magnifier of « Rechercher » at the top of a column. */
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val choice = colors.choiceColors(focused, selected, colors.textSecondary)
    val content = choice.content
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(NpDimens.RowHeight)
                .npControlFill(choice, NpDimens.MediumShape)
                .semantics { this.selected = selected }
                .npClickable(interaction, Role.Tab, onClick)
                .padding(horizontal = NpDimens.SpaceM),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Name(name, content, focused, dot, favorite, icon, Modifier.weight(1f))
        if (count != null) Count(count, selected, countPill, content.takeIf { focused })
    }
}

@Composable
private fun Count(
    count: String,
    selected: Boolean,
    pill: Boolean,
    /** The row's content colour while it is focused: the plain count follows its fill. */
    focusedContent: Color?,
) {
    val colors = NpTheme.colors
    if (pill) {
        CountPill(count, selected, focusedContent)
    } else {
        val tint = focusedContent ?: if (selected) colors.accent else colors.textTertiary
        Text(count, style = MaterialTheme.typography.bodySmall, color = tint)
    }
}

@Composable
private fun CountPill(
    count: String,
    selected: Boolean,
    /** On a focused row the pill takes the row's content colour, so it never melts into an accent fill. */
    focusedContent: Color?,
) {
    val colors = NpTheme.colors
    val (fill, text) =
        when {
            focusedContent != null -> focusedContent.copy(alpha = FOCUSED_PILL_ALPHA) to focusedContent
            selected -> colors.accent to colors.onAccent
            else -> colors.surface2 to colors.textSecondary
        }
    Text(
        count,
        style = MaterialTheme.typography.labelMedium,
        color = text,
        maxLines = 1,
        modifier =
            Modifier
                .background(fill, NpDimens.PillShape)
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
    icon: ImageVector?,
    modifier: Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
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

private const val FOCUSED_PILL_ALPHA = 0.16f
