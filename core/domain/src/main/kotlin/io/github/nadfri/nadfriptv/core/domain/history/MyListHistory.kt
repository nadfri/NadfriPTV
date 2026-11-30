package io.github.nadfri.nadfriptv.core.domain.history

import io.github.nadfri.nadfriptv.core.model.HistoryEntry

/** The « Historique » of Ma liste (SPEC-UX screen 14). */
object MyListHistory {
    /**
     * One line per movie and per series (its latest episode), latest first, watched ones included:
     * the history says what was played, not only what can be resumed.
     */
    fun of(history: List<HistoryEntry>, size: Int): List<HistoryEntry> =
        history
            .sortedByDescending { it.position.updatedAt }
            .distinctBy { entry ->
                when (entry) {
                    is HistoryEntry.MovieEntry -> "movie-${entry.movie.id}"
                    is HistoryEntry.EpisodeEntry -> "series-${entry.series.id}"
                }
            }.take(size)
}
