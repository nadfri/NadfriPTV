package io.github.nadfri.nadfriptv.core.data.work

import androidx.work.Data
import androidx.work.WorkInfo
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.model.ContentType

/** How sync progress and errors travel through WorkManager's [Data]. */
internal object SyncWorkData {
    const val KEY_PLAYLIST_ID = "playlist_id"
    const val KEY_BACKGROUND = "background"

    /** The periodic work only starts the one-time sync, which every screen watches. */
    const val KEY_TRIGGER = "trigger"
    const val KEY_NEEDS_NETWORK = "needs_network"

    /** Tag of a one-time sync the app started on its own: its end is announced (SPEC-UX § 7). */
    const val TAG_AUTOMATIC = "automatic"

    /** The one type a sync updates, as input and as a tag (« only:MOVIE ») its watchers can read. */
    const val KEY_ONLY = "only"
    private const val TAG_ONLY_PREFIX = "only:"
    private const val KEY_ERROR = "error"
    private const val KEY_NEW_MOVIES = "new_movies"
    private const val KEY_NEW_SERIES = "new_series"
    private const val WAITING = 0
    private const val RUNNING = 1
    private const val DONE = 2

    fun input(playlistId: Long, background: Boolean, only: ContentType? = null): Data =
        Data
            .Builder()
            .putLong(KEY_PLAYLIST_ID, playlistId)
            .putBoolean(KEY_BACKGROUND, background)
            .apply { only?.let { putString(KEY_ONLY, it.name) } }
            .build()

    fun readOnly(data: Data): ContentType? = ContentType.entries.firstOrNull { it.name == data.getString(KEY_ONLY) }

    fun onlyTag(type: ContentType) = TAG_ONLY_PREFIX + type.name

    private fun readOnly(tags: Set<String>): ContentType? = ContentType.entries.firstOrNull { onlyTag(it) in tags }

    fun trigger(playlistId: Long, needsNetwork: Boolean): Data =
        Data
            .Builder()
            .putLong(KEY_PLAYLIST_ID, playlistId)
            .putBoolean(KEY_TRIGGER, true)
            .putBoolean(KEY_NEEDS_NETWORK, needsNetwork)
            .build()

    fun progress(
        progress: SyncProgress,
        error: SyncError? = null,
        news: SyncNews? = null,
    ): Data {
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
        news?.let { builder.putInt(KEY_NEW_MOVIES, it.movies).putInt(KEY_NEW_SERIES, it.series) }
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

    fun readNews(data: Data): SyncNews? =
        if (data.hasKeyWithValueOfType(KEY_NEW_MOVIES, Int::class.javaObjectType)) {
            SyncNews(data.getInt(KEY_NEW_MOVIES, 0), data.getInt(KEY_NEW_SERIES, 0))
        } else {
            null
        }

    fun status(info: WorkInfo?): SyncStatus {
        val automatic = info != null && TAG_AUTOMATIC in info.tags
        val only = info?.let { readOnly(it.tags) }
        return when (info?.state) {
            null, WorkInfo.State.CANCELLED -> SyncStatus.Idle
            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> SyncStatus.Queued
            WorkInfo.State.RUNNING -> SyncStatus.Running(readProgress(info.progress), only)
            WorkInfo.State.SUCCEEDED ->
                SyncStatus.Succeeded(readProgress(info.outputData), readNews(info.outputData), automatic)
            WorkInfo.State.FAILED ->
                SyncStatus.Failed(readError(info.outputData), readProgress(info.outputData), automatic, only)
        }
    }
}
