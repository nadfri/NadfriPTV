package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.ContentType

/** What the update line at the top of Home says: what runs, what the last update brought, or why it failed. */
@Immutable
sealed interface UpdateState {
    /** Nothing running. [news] is known only right after an update, never after the first load. */
    data class Idle(val lastSyncAt: Long?, val news: SyncNews? = null) : UpdateState

    /** Queued until the box has network: no use saying it is running. */
    data object WaitingForNetwork : UpdateState

    /**
     * Channels, then films, then series, each with what is read so far; only [only] when one type is
     * updated from its own screen.
     */
    data class Running(val progress: SyncProgress, val only: ContentType? = null) : UpdateState

    data class Failed(val error: SyncError) : UpdateState

    val busy: Boolean get() = this is Running || this is WaitingForNetwork
}

internal fun SyncStatus.toUpdateState(lastSyncAt: Long?): UpdateState =
    when (this) {
        SyncStatus.Idle -> UpdateState.Idle(lastSyncAt)
        SyncStatus.Queued -> UpdateState.WaitingForNetwork
        is SyncStatus.Running -> UpdateState.Running(progress, only)
        is SyncStatus.Succeeded -> UpdateState.Idle(lastSyncAt, news)
        is SyncStatus.Failed -> UpdateState.Failed(error)
    }
