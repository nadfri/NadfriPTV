package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.controlColors
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** One choice in a vertical list of options (language, subtitles, theme…). Selected = check mark. */
@Composable
fun NpRadioRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    /** Shown before the label: the icon of an app, for instance. */
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val resting = if (selected) colors.surface2 else colors.background.copy(alpha = 0f)
    val (container, content) = colors.controlColors(focused, resting, colors.textPrimary)
    val detail = if (focused) content.copy(alpha = DETAIL_ALPHA) else colors.textTertiary
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = NpDimens.RowHeight)
                .background(container, NpDimens.MediumShape)
                .semantics { this.selected = selected }
                .npClickable(interaction, Role.RadioButton, onSelect)
                .padding(horizontal = NpDimens.SpaceM, vertical = NpDimens.SpaceS),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = content)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = detail)
            }
        }
        if (selected) {
            Icon(
                NpIcons.Check,
                contentDescription = null,
                tint = if (focused) content else colors.accent,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

private const val DETAIL_ALPHA = 0.72f
