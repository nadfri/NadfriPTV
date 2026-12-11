package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Playlist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Records the syncs asked for; [status] is set by the test. */
class FakeCatalogSyncController : CatalogSyncController {
    val status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)

    /** Each sync started, with the one type it updates (null: everything). */
    val started = mutableListOf<Pair<Playlist, ContentType?>>()

    override fun syncNow(playlist: Playlist, only: ContentType?) {
        started += playlist to only
    }

    override fun status(playlistId: Long): Flow<SyncStatus> = status
}
