package io.github.nadfri.nadfriptv.core.data.work

import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.runningFold

/** The end of an automatic update, announced over any screen (SPEC-UX § 7). */
sealed interface SyncNotice {
    data class Updated(val news: SyncNews?) : SyncNotice

    data class Failed(val error: SyncError) : SyncNotice
}

/**
 * Turns the statuses of one playlist's sync into notices: one when an automatic sync seen running ends.
 * A result already there when watching starts (a sync of a previous launch) is never announced, nor the
 * end of a sync the user started: the screen they started it from says how it went.
 */
fun Flow<SyncStatus>.automaticEndings(): Flow<SyncNotice> =
    runningFold(Watch()) { watch, status ->
        val notice =
            if (watch.previous is SyncStatus.Queued || watch.previous is SyncStatus.Running) {
                when (status) {
                    is SyncStatus.Succeeded -> SyncNotice.Updated(status.news).takeIf { status.automatic }
                    is SyncStatus.Failed -> SyncNotice.Failed(status.error).takeIf { status.automatic }
                    else -> null
                }
            } else {
                null
            }
        Watch(status, notice)
    }.mapNotNull { it.notice }

private data class Watch(val previous: SyncStatus? = null, val notice: SyncNotice? = null)
