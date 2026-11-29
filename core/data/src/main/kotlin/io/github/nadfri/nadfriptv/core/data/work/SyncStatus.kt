package io.github.nadfri.nadfriptv.core.data.work

import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.model.Playlist
import kotlinx.coroutines.flow.Flow

/** State of the user-visible sync of one playlist. */
sealed interface SyncStatus {
    /** Never started here (or cancelled). */
    data object Idle : SyncStatus

    /** Waiting for the network, or for the next try after a network failure. */
    data object Queued : SyncStatus

    data class Running(val progress: SyncProgress) : SyncStatus

    data class Succeeded(val progress: SyncProgress) : SyncStatus

    data class Failed(val error: SyncError, val progress: SyncProgress) : SyncStatus
}

/** Starts syncs in the background (they outlive the screen) and reports how they go. */
interface CatalogSyncController {
    /** Starts a sync now, unless one is already queued or running for this playlist. */
    fun syncNow(playlist: Playlist)

    fun status(playlistId: Long): Flow<SyncStatus>
}
