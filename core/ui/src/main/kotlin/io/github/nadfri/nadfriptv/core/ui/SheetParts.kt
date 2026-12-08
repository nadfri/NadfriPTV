package io.github.nadfri.nadfriptv.core.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.component.NpBackButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIconButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.npRailFocus
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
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
 * The first line of a sheet: « Retour », then [kind] (« FILM · ACTION ») once the title is known. Side
 * by side, they leave the height of a line to the rest of the sheet. [modifier] goes to « Retour ».
 */
@Composable
fun SheetTopLine(
    kind: String?,
    modifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceL), verticalAlignment = Alignment.CenterVertically) {
        SheetBackButton(modifier)
        kind?.let { SheetKind(it) }
    }
}

/**
 * « Retour » at the top left: the same as the remote's Back, which the navigation already handles,
 * so the sheets need no extra callback.
 */
@Composable
fun SheetBackButton(modifier: Modifier = Modifier) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val rail = npRailFocus
    NpBackButton(
        stringResource(R.string.sheet_back),
        onClick = { dispatcher?.onBackPressed() },
        modifier = modifier.focusProperties { if (rail != null) left = rail },
    )
}
