package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRadioRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpSwitch
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayers
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerOverlay
import io.github.nadfri.nadfriptv.feature.player.R

/**
 * Screen 12: the built-in player, then VLC, MX Player and the other installed players. Where they
 * start is written once at the top and never moves; each player says how its position comes back.
 */
@Composable
internal fun PlayerChooser(
    chooser: PlayerOverlay.Chooser,
    title: String,
    onEvent: (PlayerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Off until the user turns it on: picking a player for one title never changes the default.
    var always by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    DialogBox(modifier) {
        Text(stringResource(R.string.player_chooser_title), style = MaterialTheme.typography.titleLarge)
        val start =
            if (chooser.startMs > 0) {
                stringResource(R.string.player_chooser_resume_at, title, clockText(chooser.startMs))
            } else {
                stringResource(R.string.player_chooser_from_start, title)
            }
        Text(start, style = MaterialTheme.typography.bodyMedium, color = NpTheme.colors.textSecondary)
        PlayerRows(chooser, focus) { app -> onEvent(PlayerEvent.ChoosePlayer(app, always)) }
        NpSwitch(stringResource(R.string.player_chooser_always), always, { always = it })
    }
}

/** One row per player, with a badge in place of its icon (reading app icons would cost a disk read). */
@Composable
private fun PlayerRows(
    chooser: PlayerOverlay.Chooser,
    focus: FocusRequester,
    onChoose: (ExternalPlayerApp?) -> Unit,
) {
    NpRadioRow(
        label = stringResource(R.string.player_chooser_builtin),
        selected = chooser.defaultPackage == null,
        onSelect = { onChoose(null) },
        modifier = Modifier.focusRequester(focus),
        description = stringResource(R.string.player_chooser_builtin_hint),
        leading = { AppBadge(stringResource(R.string.player_chooser_builtin_badge), builtIn = true) },
    )
    chooser.players.forEach { app ->
        val exact = ExternalPlayers.returnsPosition(app)
        val hint = if (exact) R.string.player_chooser_exact else R.string.player_chooser_estimated
        NpRadioRow(
            label = app.label,
            selected = app.packageName == chooser.defaultPackage,
            onSelect = { onChoose(app) },
            description = stringResource(hint),
            leading = { AppBadge(initials(app.label)) },
        )
    }
    if (chooser.players.isEmpty()) {
        Text(stringResource(R.string.player_chooser_none), style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * A small square with the initials of a player: the accent for the built-in one, surface2 for the
 * others, so it stands out from the dialog (surface1).
 */
@Composable
private fun AppBadge(
    text: String,
    builtIn: Boolean = false,
) {
    val colors = NpTheme.colors
    Box(
        Modifier
            .size(BadgeSize)
            .background(if (builtIn) colors.accent else colors.surface2, NpDimens.SmallShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (builtIn) colors.onAccent else colors.textPrimary,
            maxLines = 1,
        )
    }
}

/** « VLC » stays VLC, « MX Player » gives MP, « Just Player » JP. */
internal fun initials(label: String): String {
    val words = label.split(' ', '-', '_').filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words.single().take(MAX_INITIALS).uppercase()
        else -> words.take(2).joinToString("") { it.take(1) }.uppercase()
    }
}

private const val MAX_INITIALS = 3
private val BadgeSize = 28.dp
