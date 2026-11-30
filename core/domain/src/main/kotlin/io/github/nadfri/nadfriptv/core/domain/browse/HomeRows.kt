package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series

/** A movie or a series in a mixed row of the Home screen. */
sealed interface Title {
    val id: Long
    val name: String
    val posterUrl: String?
    val rating: Float?

    data class OfMovie(val movie: Movie) : Title {
        override val id get() = movie.id
        override val name get() = movie.name
        override val posterUrl get() = movie.posterUrl
        override val rating get() = movie.rating
    }

    data class OfSeries(val series: Series) : Title {
        override val id get() = series.id
        override val name get() = series.name
        override val posterUrl get() = series.posterUrl
        override val rating get() = series.rating
    }
}

/** What goes in each Home row (SPEC-UX screen 03 and § 9). */
object HomeRows {
    /** « Continuer à regarder »: started and not finished, latest first. */
    fun resume(history: List<HistoryEntry>, size: Int): List<HistoryEntry> =
        history
            .distinctBy { it.position.contentType to it.position.contentId }
            .filter { ResumeRules.resumeAt(it.position) != null }
            .sortedByDescending { it.position.updatedAt }
            .take(size)

    /** « Nouveautés »: movies by date added and series by last update, newest first; undated ones last. */
    fun newest(movies: List<Movie>, series: List<Series>, size: Int): List<Title> =
        mixed(movies, series)
            .sortedWith(compareByDescending<Pair<Title, Long?>> { it.second ?: Long.MIN_VALUE })
            .map { it.first }
            .take(size)

    /** « Les mieux notés »: best rating first, ties by name; unrated content is never shown. */
    fun topRated(movies: List<Movie>, series: List<Series>, size: Int): List<Title> =
        mixed(movies, series)
            .map { it.first }
            .filter { (it.rating ?: 0f) > 0f }
            .sortedWith(compareByDescending<Title> { it.rating }.thenBy { it.name })
            .take(size)

    private fun mixed(movies: List<Movie>, series: List<Series>): List<Pair<Title, Long?>> =
        movies.map { Title.OfMovie(it) to it.addedAt } + series.map { Title.OfSeries(it) to it.lastModifiedAt }
}
