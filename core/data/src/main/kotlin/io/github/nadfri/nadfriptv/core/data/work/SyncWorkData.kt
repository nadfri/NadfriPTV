package io.github.nadfri.nadfriptv.core.data.work

import androidx.work.Data
import androidx.work.WorkInfo
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.model.ContentType

/** How sync progress and errors travel through WorkManager's [Data]. */
internal object SyncWorkData {
    const val KEY_PLAYLIST_ID = "playlist_id"
    const val KEY_BACKGROUND = "background"
    private const val KEY_ERROR = "error"
    private const val WAITING = 0
    private const val RUNNING = 1
    private const val DONE = 2

    fun input(playlistId: Long, background: Boolean): Data =
        Data
            .Builder()
            .putLong(KEY_PLAYLIST_ID, playlistId)
            .putBoolean(KEY_BACKGROUND, background)
            .build()

    fun progress(progress: SyncProgress, error: SyncError? = null): Data {
        val builder = Data.Builder()
        ContentType.entries.forEach { type ->
            val (state, items, categories) =
                when (val value = progress[type]) {
                    TypeProgress.Waiting -> Triple(WAITING, 0, 0)
                    is TypeProgress.Running -> Triple(RUNNING, value.items, 0)
                    is TypeProgress.Done -> Triple(DONE, value.items, value.categories)
                }
            builder
                .putInt("${type.name}_state", state)
                .putInt("${type.name}_items", items)
                .putInt("${type.name}_categories", categories)
        }
        error?.let { builder.putString(KEY_ERROR, it.name) }
        return builder.build()
    }

    fun readProgress(data: Data): SyncProgress =
        ContentType.entries.fold(SyncProgress()) { progress, type ->
            val items = data.getInt("${type.name}_items", 0)
            val value =
                when (data.getInt("${type.name}_state", WAITING)) {
                    RUNNING -> TypeProgress.Running(items)
                    DONE -> TypeProgress.Done(items, data.getInt("${type.name}_categories", 0))
                    else -> TypeProgress.Waiting
                }
            progress.with(type, value)
        }

    fun readError(data: Data): SyncError =
        SyncError.entries.firstOrNull { it.name == data.getString(KEY_ERROR) } ?: SyncError.SERVER_ERROR

    fun status(info: WorkInfo?): SyncStatus =
        when (info?.state) {
            null, WorkInfo.State.CANCELLED -> SyncStatus.Idle
            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> SyncStatus.Queued
            WorkInfo.State.RUNNING -> SyncStatus.Running(readProgress(info.progress))
            WorkInfo.State.SUCCEEDED -> SyncStatus.Succeeded(readProgress(info.outputData))
            WorkInfo.State.FAILED -> SyncStatus.Failed(readError(info.outputData), readProgress(info.outputData))
        }
}
