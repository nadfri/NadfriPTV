package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.animateFocusScale
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.focus.scaleFrom
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * Round button of the player bar: an icon, and an optional short [value] beside it (« 5.1 »,
 * « 1,25× », « FHD »). [contentDescription] is what TalkBack says.
 */
@Composable
fun NpIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    style: NpButtonStyle = NpButtonStyle.Secondary,
    /** Colour of the icon alone, when it carries a meaning (the pink heart of a favourite). */
    iconTint: Color? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val container = if (style == NpButtonStyle.Primary) colors.accent else colors.surface2
    val content = if (style == NpButtonStyle.Primary) colors.onAccent else colors.textPrimary
    Row(
        modifier =
            modifier
                .zIndex(if (focused) 1f else 0f)
                .scaleFrom(animateFocusScale(focused))
                .npFocusRing(focused, NpDimens.PillShape, colors.accent)
                .background(container, NpDimens.PillShape)
                .npClickable(interaction, Role.Button, onClick)
                .semantics { this.contentDescription = contentDescription }
                .height(NpDimens.ButtonHeight)
                .defaultMinSize(minWidth = NpDimens.ButtonHeight)
                .padding(horizontal = if (value == null) NpDimens.SpaceM else NpDimens.SpaceL),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint ?: content, modifier = Modifier.size(IconSize))
        if (value != null) {
            Text(text = value, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
        }
    }
}

private val IconSize = 18.dp
