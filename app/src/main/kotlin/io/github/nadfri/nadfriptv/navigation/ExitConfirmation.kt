package io.github.nadfri.nadfriptv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.R
import io.github.nadfri.nadfriptv.core.designsystem.component.NpConfirmDialog

/** Asked when Back would leave the app: pressing Back once too often must never quit by accident. */
@Composable
internal fun ExitConfirmation(
    onExit: () -> Unit,
    onStay: () -> Unit,
) {
    NpConfirmDialog(
        title = stringResource(R.string.exit_title, stringResource(R.string.app_name)),
        confirmText = stringResource(R.string.exit_confirm),
        dismissText = stringResource(R.string.exit_stay),
        onConfirm = onExit,
        onDismiss = onStay,
    )
}
