package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.NpControlColors
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npControlFill
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpColors
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * An action at the top of a category column (« Mettre à jour »). Same size as a [NpCategoryRow], but
 * focused it turns translucent green, not the accent: it never reads as one more category. [status]
 * sits on the right (« il y a 2 h », « 8 412 »); [busy] draws a thin bar along the bottom.
 */
@Composable
fun NpActionRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    status: String? = null,
    /** Colour of [status] at rest; null for the quiet tertiary text. */
    statusColor: Color? = null,
    busy: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors.actionColors(focused)
    Box(
        modifier
            .fillMaxWidth()
            .height(NpDimens.RowHeight)
            .npControlFill(colors, NpDimens.MediumShape)
            .npClickable(interaction, Role.Button, onClick),
    ) {
        ActionContent(label, icon, colors.content, status?.let { it to (if (focused) colors.content else statusColor) })
        if (busy) {
            NpProgressBar(
                fraction = null,
                color = NpTheme.colors.success,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = NpDimens.SpaceM).height(3.dp),
            )
        }
    }
}

/** Icon, label, and the status on the right in its colour (null: the quiet tertiary text). */
@Composable
private fun ActionContent(
    label: String,
    icon: ImageVector,
    content: Color,
    status: Pair<String, Color?>?,
) {
    Row(
        Modifier.fillMaxSize().padding(horizontal = NpDimens.SpaceM),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(NpDimens.RowIconSize))
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (status != null) {
            Text(
                status.first,
                style = MaterialTheme.typography.bodySmall,
                color = status.second ?: NpTheme.colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

/** Translucent green when focused, without a ring; nothing but the text at rest. */
fun NpColors.actionColors(focused: Boolean): NpControlColors =
    if (focused) {
        NpControlColors(container = success.copy(alpha = ACTION_FILL_ALPHA), content = textPrimary)
    } else {
        NpControlColors(background.copy(alpha = 0f), textSecondary)
    }

private const val ACTION_FILL_ALPHA = 0.28f
