package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.controlColors
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

enum class NpButtonStyle { Primary, Secondary }

/** Button. Primary = filled with the accent (one per screen), Secondary = neutral. */
@Composable
fun NpButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: NpButtonStyle = NpButtonStyle.Secondary,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val (container, content) =
        colors.controlColors(
            focused,
            container = if (style == NpButtonStyle.Primary) colors.accent else colors.surface2,
            content = if (style == NpButtonStyle.Primary) colors.onAccent else colors.textPrimary,
        )
    Row(
        modifier =
            modifier
                .background(container, NpDimens.ControlShape)
                .npClickable(interaction, Role.Button, onClick)
                .height(NpDimens.ButtonHeight)
                .padding(horizontal = NpDimens.SpaceXl),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(NpDimens.IconSize))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
    }
}

/** The small « Retour » button at the top left of full-screen pages, quieter than the actions. */
@Composable
fun NpBackButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = NpSmallButton(text, onClick, modifier, NpIcons.Back)

/** A small quiet button (« Retour », « Voir plus »): a side action that must not compete with the buttons. */
@Composable
fun NpSmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val (container, content) =
        colors.controlColors(focused, colors.textPrimary.copy(alpha = BACK_ALPHA), colors.textSecondary)
    Row(
        modifier =
            modifier
                .background(container, SmallButtonShape)
                .npClickable(interaction, Role.Button, onClick)
                .height(BackHeight)
                .padding(start = if (icon != null) 6.dp else 10.dp, end = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(12.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

private const val BACK_ALPHA = 0.08f
private val BackHeight = 26.dp

/** 26 dp tall: 8 dp keeps it in the family of the 12 dp, 40 dp tall buttons. */
private val SmallButtonShape = RoundedCornerShape(8.dp)
