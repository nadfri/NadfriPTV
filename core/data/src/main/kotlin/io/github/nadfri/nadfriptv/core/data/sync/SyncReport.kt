package io.github.nadfri.nadfriptv.core.data.sync

/** Rows a sync added, changed, removed or left alone, for one table. */
data class SyncCounts(val added: Int = 0, val updated: Int = 0, val removed: Int = 0, val unchanged: Int = 0) {
    operator fun plus(other: SyncCounts) =
        SyncCounts(
            added + other.added,
            updated + other.updated,
            removed + other.removed,
            unchanged + other.unchanged,
        )

    val total get() = added + updated + unchanged
}

data class SyncReport(
    val channels: SyncCounts,
    val movies: SyncCounts,
    val series: SyncCounts,
    val episodes: SyncCounts = SyncCounts(),
    val durationMs: Long,
)
