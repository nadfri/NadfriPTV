package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series
import kotlin.random.Random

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
    /**
     * « Continuer à regarder »: started and not finished, latest first. A series shows once, at the episode
     * watched last: when that one was finished, its older episodes do not come back.
     */
    fun resume(history: List<HistoryEntry>, size: Int): List<HistoryEntry> =
        history
            .sortedByDescending { it.position.updatedAt }
            .distinctBy { it.title }
            .filter { ResumeRules.resumeAt(it.position) != null }
            .take(size)

    /** What a resume card stands for: a film, or a whole series. */
    private val HistoryEntry.title: Pair<String, Long>
        get() =
            when (this) {
                is HistoryEntry.MovieEntry -> "movie" to movie.id
                is HistoryEntry.EpisodeEntry -> "series" to series.id
            }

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
            .sortedWith(byRating)
            .take(size)

    /**
     * « Les mieux notés » on Home: a draw of the [day] among the [TOP_POOL] best rated, [TOP_MIN_RATING] and
     * more, so the same titles rated 10 do not take the row for good. The row stays the same all day and
     * changes the next, always sorted by rating. With too few such titles, simply the best rated.
     */
    fun topRatedOfTheDay(movies: List<Movie>, series: List<Series>, size: Int, day: Long): List<Title> {
        val ranked = topRated(movies, series, TOP_POOL)
        val pool = ranked.filter { (it.rating ?: 0f) >= TOP_MIN_RATING }
        if (pool.size <= size) return ranked.take(size)
        return pool.shuffled(Random(day)).take(size).sortedWith(byRating)
    }

    /**
     * The titles a row's « Voir tout » card shows in its pile: the first of [ranked] the [row] does not show,
     * a glimpse of what the full list holds.
     */
    fun next(row: List<Title>, ranked: List<Title>, count: Int = PEEK): List<Title> =
        ranked.filterNot { it in row }.take(count)

    /**
     * How many titles « Nouveautés » lists: the category of Films and Séries, and the « Voir tout » of
     * Home's rows of new titles. Not the whole catalogue: past them, the titles are no longer new.
     */
    const val NEWEST_LIMIT = 40

    /** How many posters the « Voir tout » card piles up. */
    const val PEEK = 3

    /** How many of the best rated films and series the draw of the day picks from. */
    const val TOP_POOL = 60

    const val TOP_MIN_RATING = 7.5f

    private val byRating = compareByDescending<Title> { it.rating }.thenBy { it.name }

    private fun mixed(movies: List<Movie>, series: List<Series>): List<Pair<Title, Long?>> =
        movies.map { Title.OfMovie(it) to it.addedAt } + series.map { Title.OfSeries(it) to it.lastModifiedAt }
}
