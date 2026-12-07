package io.github.nadfri.nadfriptv.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.nadfri.nadfriptv.R
import io.github.nadfri.nadfriptv.core.data.work.SyncNotice
import io.github.nadfri.nadfriptv.core.designsystem.component.NpToast
import io.github.nadfri.nadfriptv.core.designsystem.component.NpToastStyle
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.ui.message
import io.github.nadfri.nadfriptv.core.ui.syncNewsText

/**
 * Says in a corner how an automatic update ended. [hidden] on screens that already say it (Home) or
 * where it would get in the way (the player).
 */
@Composable
internal fun SyncNoticeHost(
    hidden: Boolean,
    viewModel: SyncNoticeViewModel = hiltViewModel(),
) {
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    SyncNoticeToast(notice.takeUnless { hidden })
}

/** The last notice stays drawn while it fades out. */
@Composable
internal fun SyncNoticeToast(notice: SyncNotice?) {
    var last by remember { mutableStateOf(notice) }
    if (notice != null && notice != last) last = notice
    val visible = notice != null
    Box(Modifier.fillMaxSize().padding(NpDimens.SpaceXl), contentAlignment = Alignment.BottomEnd) {
        when (val shown = last) {
            is SyncNotice.Updated ->
                NpToast(
                    visible = visible,
                    title = stringResource(R.string.sync_notice_updated),
                    body = shown.news?.let { syncNewsText(it) },
                )
            is SyncNotice.Failed ->
                NpToast(
                    visible = visible,
                    title = stringResource(R.string.sync_notice_failed),
                    body = stringResource(shown.error.message()),
                    style = NpToastStyle.Error,
                )
            null -> Unit
        }
    }
}
