package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * A question with two answers. The safe answer [dismissText] is the primary button and holds the focus,
 * so a key pressed out of habit never confirms; Back dismisses too.
 */
@Composable
fun NpConfirmDialog(
    title: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val safe = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val colors = NpTheme.colors
        Column(
            Modifier
                .widthIn(min = DialogMinWidth)
                .background(colors.surface1, NpDimens.LargeShape)
                .border(1.dp, colors.textPrimary.copy(alpha = BORDER_ALPHA), NpDimens.LargeShape)
                .padding(NpDimens.SpaceXl),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM)) {
                NpButton(dismissText, onDismiss, Modifier.focusRequester(safe), style = NpButtonStyle.Primary)
                NpButton(confirmText, onConfirm)
            }
        }
    }
    LaunchedEffect(Unit) { safe.requestFocus() }
}

/**
 * A long text to read in full (a plot cut on a sheet), with a single « Fermer » that holds the focus;
 * Back closes too. Taller than the screen, the text scrolls under the title.
 */
@Composable
fun NpTextDialog(
    title: String,
    text: String,
    closeText: String,
    onDismiss: () -> Unit,
) {
    val close = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val colors = NpTheme.colors
        Column(
            Modifier
                .widthIn(max = TextDialogWidth)
                .heightIn(max = TextDialogMaxHeight)
                .background(colors.surface1, NpDimens.LargeShape)
                .border(1.dp, colors.textPrimary.copy(alpha = BORDER_ALPHA), NpDimens.LargeShape)
                .padding(NpDimens.SpaceXl),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
            Text(
                text,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            )
            NpButton(closeText, onDismiss, Modifier.focusRequester(close), style = NpButtonStyle.Primary)
        }
        // Inside the dialog: its window takes the focus after the sheet's button that opened it.
        LaunchedEffect(Unit) { close.requestFocus() }
    }
}

private const val BORDER_ALPHA = 0.1f
private val TextDialogWidth = 640.dp
private val TextDialogMaxHeight = 440.dp
private val DialogMinWidth = 280.dp
