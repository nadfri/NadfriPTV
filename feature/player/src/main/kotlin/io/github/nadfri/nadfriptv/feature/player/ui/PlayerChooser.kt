package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRadioRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSwitch
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerKind
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerOverlay
import io.github.nadfri.nadfriptv.feature.player.R

/** Screen 12: the built-in player, then VLC, MX Player and the other installed players. */
@Composable
internal fun PlayerChooser(
    chooser: PlayerOverlay.Chooser,
    title: String,
    positionMs: Long,
    onEvent: (PlayerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var always by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    DialogBox(modifier) {
        Text(stringResource(R.string.player_chooser_title), style = MaterialTheme.typography.titleLarge)
        Text(title, style = MaterialTheme.typography.bodyMedium, color = NpTheme.colors.textSecondary)
        PlayerRows(chooser, clockText(positionMs), focus) { app -> onEvent(PlayerEvent.ChoosePlayer(app, always)) }
        NpSwitch(stringResource(R.string.player_chooser_always), always, { always = it })
        Text(
            stringResource(R.string.player_chooser_note),
            style = MaterialTheme.typography.bodySmall,
            color = NpTheme.colors.textTertiary,
        )
    }
}

/** One row per player; [start] is where they open the content. */
@Composable
private fun PlayerRows(
    chooser: PlayerOverlay.Chooser,
    start: String,
    focus: FocusRequester,
    onChoose: (ExternalPlayerApp?) -> Unit,
) {
    NpRadioRow(
        label = stringResource(R.string.player_chooser_builtin),
        selected = chooser.defaultPackage == null,
        onSelect = { onChoose(null) },
        modifier = Modifier.focusRequester(focus),
        description = stringResource(R.string.player_chooser_builtin_hint),
    )
    chooser.players.forEach { app ->
        val hint =
            if (app.kind ==
                ExternalPlayerKind.OTHER
            ) {
                R.string.player_chooser_estimated
            } else {
                R.string.player_chooser_exact
            }
        NpRadioRow(
            label = app.label,
            selected = app.packageName == chooser.defaultPackage,
            onSelect = { onChoose(app) },
            description = stringResource(hint, start),
        )
    }
    if (chooser.players.isEmpty()) {
        Text(stringResource(R.string.player_chooser_none), style = MaterialTheme.typography.bodyMedium)
    }
}
