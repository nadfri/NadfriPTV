package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRing
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

private val TrackWidth = 44.dp
private val TrackHeight = 24.dp
private val KnobSize = 18.dp
private val KnobPadding = 3.dp

/** A setting that is on or off. The whole row takes the focus, OK toggles it. */
@Composable
fun NpSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val knobOffset =
        animateDpAsState(
            targetValue = if (checked) TrackWidth - KnobSize - KnobPadding else KnobPadding,
            animationSpec = if (NpTheme.motion.reduced) snap() else tween(),
            label = "npSwitchKnob",
        )
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = NpDimens.RowHeight + 8.dp)
                .npFocusRing(focused, NpDimens.MediumShape, colors.accent)
                .background(if (focused) colors.surface2 else colors.surface1, NpDimens.MediumShape)
                .semantics { toggleableState = ToggleableState(checked) }
                .npClickable(interaction, Role.Switch, onClick = { onCheckedChange(!checked) })
                .padding(horizontal = NpDimens.SpaceM, vertical = NpDimens.SpaceS),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
            }
        }
        SwitchTrack(checked)
    }
}

@Composable
private fun SwitchTrack(checked: Boolean) {
    val colors = NpTheme.colors
    val knobOffset =
        animateDpAsState(
            targetValue = if (checked) TrackWidth - KnobSize - KnobPadding else KnobPadding,
            animationSpec = if (NpTheme.motion.reduced) snap() else tween(),
            label = "npSwitchKnob",
        )
    Box(
        Modifier
            .size(TrackWidth, TrackHeight)
            .background(if (checked) colors.accent else colors.surface2, NpDimens.PillShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset { IntOffset(knobOffset.value.roundToPx(), 0) }
                .size(KnobSize)
                .background(if (checked) colors.onAccent else colors.textTertiary, NpDimens.PillShape),
        )
    }
}
