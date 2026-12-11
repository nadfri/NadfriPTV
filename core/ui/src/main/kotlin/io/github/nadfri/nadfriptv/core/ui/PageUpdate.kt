package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** What the « Mettre à jour » row of TV en direct, Films or Séries says about its own type. */
@Immutable
sealed interface PageUpdate {
    /** Nothing running. [lastSyncAt]: last update that covered this type, null if never. */
    data class Idle(val lastSyncAt: Long?, val now: Long) : PageUpdate

    /** Queued until the box has network. */
    data object Waiting : PageUpdate

    /** [items] of this type read so far; null while another type is read (a whole update). */
    data class Running(val items: Int?) : PageUpdate

    data class Failed(val error: SyncError) : PageUpdate

    val busy: Boolean get() = this is Running || this is Waiting
}

/**
 * [type]'s view of the playlist's sync: a failure of another type alone is none of its business, and
 * while a whole update reads the other types, this one only says it runs.
 */
fun SyncStatus.toPageUpdate(type: ContentType, lastSyncAt: Long?, now: Long): PageUpdate =
    when (this) {
        SyncStatus.Idle, is SyncStatus.Succeeded -> PageUpdate.Idle(lastSyncAt, now)
        SyncStatus.Queued -> PageUpdate.Waiting
        is SyncStatus.Running ->
            PageUpdate.Running(
                when (val step = progress[type]) {
                    TypeProgress.Waiting -> null
                    is TypeProgress.Running -> step.items
                    is TypeProgress.Done -> step.items
                },
            )
        is SyncStatus.Failed ->
            if (only == null || only == type) PageUpdate.Failed(error) else PageUpdate.Idle(lastSyncAt, now)
    }

/** The « Mettre à jour » row of one type's screen: its state, and the update it starts. */
@OptIn(ExperimentalCoroutinesApi::class)
class PageUpdater(
    private val browse: BrowseRepository,
    private val sync: CatalogSyncController,
    private val clock: Clock,
) {
    fun state(type: ContentType): Flow<PageUpdate> =
        browse.session.flatMapLatest { session ->
            val playlist = session?.playlist ?: return@flatMapLatest flowOf(PageUpdate.Idle(null, clock.now()))
            sync.status(playlist.id).map { it.toPageUpdate(type, playlist.lastSyncOf(type), clock.now()) }
        }

    /** Updates [type] alone; a sync already queued or running is left alone. */
    suspend fun start(type: ContentType) {
        browse.session.first()?.let { sync.syncNow(it.playlist, only = type) }
    }
}
