package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.model.SeriesDetails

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

/** What opening a series loaded: how its episodes changed, and its sheet when the provider has one. */
data class EpisodesSync(val counts: SyncCounts = SyncCounts(), val details: SeriesDetails? = null)
