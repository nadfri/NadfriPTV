package io.github.nadfri.nadfriptv.core.model

/** Something the user played, with where they stopped (Home « Continuer à regarder », My list). */
sealed interface HistoryEntry {
    val position: PlaybackPosition

    data class MovieEntry(val movie: Movie, override val position: PlaybackPosition) : HistoryEntry

    data class EpisodeEntry(
        val series: Series,
        val episode: Episode,
        override val position: PlaybackPosition,
    ) : HistoryEntry
}
