package io.github.nadfri.nadfriptv.core.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRadioRow
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.ui.R

/** What the « Lecteur » button and its list do. */
@Immutable
class PlayerPickerActions(
    val onOpen: () -> Unit = {},
    /** Null is the built-in player. */
    val onChoose: (PlayerChoice?) -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/**
 * « ▶ ExoPlayer », or the remembered player's name: OK opens the list of players, and the one picked
 * there is remembered for the next times. Nothing plays from here.
 */
@Composable
fun PlayerPickerButton(
    state: PlayerPickerState,
    actions: PlayerPickerActions,
    modifier: Modifier = Modifier,
) {
    val builtIn = stringResource(R.string.player_builtin)
    NpButton(state.name ?: builtIn, actions.onOpen, modifier, icon = NpIcons.Play)
    state.choices?.let { PlayerPickerDialog(it, state.packageName, actions) }
}

@Composable
private fun PlayerPickerDialog(
    choices: List<PlayerChoice>,
    selected: String?,
    actions: PlayerPickerActions,
) {
    val first = remember { FocusRequester() }
    Dialog(onDismissRequest = actions.onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val colors = NpTheme.colors
        Column(
            Modifier
                .widthIn(min = DialogMinWidth, max = DialogMaxWidth)
                .background(colors.surface1, NpDimens.LargeShape)
                .border(1.dp, colors.textPrimary.copy(alpha = BORDER_ALPHA), NpDimens.LargeShape)
                .padding(NpDimens.SpaceXl),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        ) {
            Text(stringResource(R.string.player_picker_title), style = MaterialTheme.typography.titleLarge)
            NpRadioRow(
                label = stringResource(R.string.player_builtin),
                selected = selected == null,
                onSelect = { actions.onChoose(null) },
                modifier = Modifier.focusRequester(first),
                description = stringResource(R.string.player_builtin_hint),
            )
            choices.forEach { choice ->
                NpRadioRow(
                    label = choice.label,
                    selected = choice.packageName == selected,
                    onSelect = { actions.onChoose(choice) },
                )
            }
            if (choices.isEmpty()) {
                Text(
                    stringResource(R.string.player_picker_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
    }
    LaunchedEffect(Unit) { first.requestFocus() }
}

private const val BORDER_ALPHA = 0.1f
private val DialogMinWidth = 400.dp
private val DialogMaxWidth = 560.dp
