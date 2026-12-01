package io.github.nadfri.nadfriptv.core.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.component.NpBackButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIconButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/** Adds to or removes from Favoris: a round button with a pink heart when kept, a grey outline when not. */
@Composable
fun FavoriteButton(
    favorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NpTheme.colors
    NpIconButton(
        icon = if (favorite) NpIcons.HeartFilled else NpIcons.Heart,
        iconTint = if (favorite) colors.favorite else colors.textTertiary,
        contentDescription =
            stringResource(
                if (favorite) R.string.sheet_remove_from_list else R.string.sheet_add_to_list,
            ),
        onClick = onToggle,
        modifier = modifier,
    )
}

/**
 * « Lecteur : Défaut ▾ » (or the chosen player's name): opens the list of players, and the one
 * picked there is kept for the next times. [playerName] null is the built-in player.
 */
@Composable
fun PlayWithButton(
    playerName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = playerName ?: stringResource(R.string.sheet_player_default)
    NpButton(stringResource(R.string.sheet_player, name), onClick, modifier, icon = NpIcons.Play)
}

/**
 * « Retour » at the top left: the same as the remote's Back, which the navigation already handles,
 * so the sheets need no extra callback.
 */
@Composable
fun SheetBackButton(modifier: Modifier = Modifier) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    NpBackButton(stringResource(R.string.sheet_back), onClick = { dispatcher?.onBackPressed() }, modifier = modifier)
}
