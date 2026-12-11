package io.github.nadfri.nadfriptv.core.data.work

import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Playlist
import kotlinx.coroutines.flow.Flow

/** State of the user-visible sync of one playlist. */
sealed interface SyncStatus {
    /** Never started here (or cancelled). */
    data object Idle : SyncStatus

    /** Waiting for the network, or for the next try after a network failure. */
    data object Queued : SyncStatus

    /** [only]: the one type updated from its own screen; null for the whole catalogue. */
    data class Running(val progress: SyncProgress, val only: ContentType? = null) : SyncStatus

    /** [automatic]: started by the app (at launch, or on schedule), not by the user. */
    data class Succeeded(
        val progress: SyncProgress,
        val news: SyncNews? = null,
        val automatic: Boolean = false,
    ) : SyncStatus

    data class Failed(
        val error: SyncError,
        val progress: SyncProgress,
        val automatic: Boolean = false,
        val only: ContentType? = null,
    ) : SyncStatus
}

/** Starts syncs in the background (they outlive the screen) and reports how they go. */
interface CatalogSyncController {
    /**
     * Starts a sync now, unless one is already queued or running for this playlist. [only] updates that
     * type alone (« Mettre à jour » of TV en direct, Films or Séries); null updates everything.
     */
    fun syncNow(playlist: Playlist, only: ContentType? = null)

    fun status(playlistId: Long): Flow<SyncStatus>
}
