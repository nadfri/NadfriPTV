package io.github.nadfri.nadfriptv.core.data.work

import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress

/**
 * Passes progress on at most every [minIntervalMs], except when a type changes stage (starts or
 * ends), which always goes through: WorkManager writes every progress update to its database.
 */
internal class ProgressThrottle(
    private val minIntervalMs: Long,
    private val nowMs: () -> Long,
    private val publish: suspend (SyncProgress) -> Unit,
) {
    private var lastAt: Long? = null
    private var lastStages: List<Int>? = null

    suspend fun offer(progress: SyncProgress) {
        val now = nowMs()
        val stages = listOf(progress.live, progress.movies, progress.series).map(::stageOf)
        val last = lastAt
        if (stages != lastStages || last == null || now - last >= minIntervalMs) {
            lastAt = now
            lastStages = stages
            publish(progress)
        }
    }

    private fun stageOf(progress: TypeProgress) =
        when (progress) {
            TypeProgress.Waiting -> 0
            is TypeProgress.Running -> 1
            is TypeProgress.Done -> 2
        }
}
