package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.component.NpActionRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

/**
 * « Mettre à jour » at the top of the category column of TV en direct, Films or Séries: it updates that
 * type alone. Kept in place while running (OK then does nothing), so the focus never jumps away.
 */
@Composable
fun PageUpdateRow(
    update: PageUpdate,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val format = rememberNpNumberFormat()
    val label =
        when (update) {
            is PageUpdate.Idle -> R.string.page_update
            PageUpdate.Waiting -> R.string.page_update_waiting
            is PageUpdate.Running -> R.string.page_update_running
            is PageUpdate.Failed -> R.string.page_update_retry
        }
    val status =
        when (update) {
            is PageUpdate.Idle ->
                update.lastSyncAt?.let { elapsedText(it, update.now) } ?: stringResource(R.string.page_update_never)
            PageUpdate.Waiting -> stringResource(R.string.page_update_waiting_network)
            is PageUpdate.Running -> update.items?.let { format.format(it) }
            is PageUpdate.Failed -> stringResource(R.string.page_update_failed)
        }
    NpActionRow(
        stringResource(label),
        NpIcons.Refresh,
        onClick = { if (!update.busy) onUpdate() },
        modifier = modifier,
        status = status,
        statusColor = if (update is PageUpdate.Failed) NpTheme.colors.live else null,
        busy = update.busy,
    )
}

/** Key and content type of the row in a category column. */
const val PAGE_UPDATE_ROW = "page_update"
