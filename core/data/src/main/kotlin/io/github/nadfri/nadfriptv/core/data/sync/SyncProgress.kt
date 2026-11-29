package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.model.ContentType

/** Where one content type stands during a sync (one row of the Synchronisation screen). */
sealed interface TypeProgress {
    data object Waiting : TypeProgress

    /** [items] read so far: providers do not announce totals, so there is no percentage. */
    data class Running(val items: Int) : TypeProgress

    data class Done(val items: Int, val categories: Int) : TypeProgress
}

/** Progress of a whole sync. Channels come first, so live TV is usable before movies and series end. */
data class SyncProgress(
    val live: TypeProgress = TypeProgress.Waiting,
    val movies: TypeProgress = TypeProgress.Waiting,
    val series: TypeProgress = TypeProgress.Waiting,
) {
    operator fun get(type: ContentType): TypeProgress =
        when (type) {
            ContentType.LIVE -> live
            ContentType.MOVIE -> movies
            ContentType.SERIES -> series
        }

    fun with(type: ContentType, progress: TypeProgress): SyncProgress =
        when (type) {
            ContentType.LIVE -> copy(live = progress)
            ContentType.MOVIE -> copy(movies = progress)
            ContentType.SERIES -> copy(series = progress)
        }
}

/** Receives each new progress snapshot; called from the sync's coroutine. */
fun interface SyncProgressListener {
    suspend fun onProgress(progress: SyncProgress)

    companion object {
        val None = SyncProgressListener {}
    }
}

/** Keeps the current snapshot and passes every change on. */
internal class ProgressTracker(private val listener: SyncProgressListener) {
    var current = SyncProgress()
        private set

    suspend fun update(type: ContentType, progress: TypeProgress) {
        val next = current.with(type, progress)
        if (next != current) {
            current = next
            listener.onProgress(next)
        }
    }

    suspend fun update(transform: (SyncProgress) -> SyncProgress) {
        val next = transform(current)
        if (next != current) {
            current = next
            listener.onProgress(next)
        }
    }
}
