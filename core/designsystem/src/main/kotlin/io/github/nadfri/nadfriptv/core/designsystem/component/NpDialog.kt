package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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

private const val BORDER_ALPHA = 0.1f
private val DialogMinWidth = 280.dp
