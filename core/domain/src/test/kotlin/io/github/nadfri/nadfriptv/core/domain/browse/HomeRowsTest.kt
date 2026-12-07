package io.github.nadfri.nadfriptv.core.domain.browse

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import org.junit.Test

class HomeRowsTest {
    private fun movie(id: Long, name: String, rating: Float? = null, addedAt: Long? = null) =
        Movie(id, 1, name, null, null, rating, null, addedAt, StreamLocator.Direct("http://example.test/$id"))

    private fun series(id: Long, name: String, rating: Float? = null, updatedAt: Long? = null) =
        Series(id, 1, name, null, null, rating, null, updatedAt)

    private fun watched(id: Long, positionMs: Long, updatedAt: Long) =
        HistoryEntry.MovieEntry(
            movie(id, "Film $id"),
            PlaybackPosition(ContentType.MOVIE, id, positionMs, durationMs = 6_000_000, updatedAt = updatedAt),
        )

    private fun episode(seriesId: Long, id: Long, positionMs: Long, updatedAt: Long) =
        HistoryEntry.EpisodeEntry(
            series(seriesId, "Série $seriesId"),
            Episode(id, seriesId, 1, id.toInt(), "Épisode $id", null, null, StreamLocator.Direct("http://e.test/$id")),
            PlaybackPosition(ContentType.SERIES, id, positionMs, durationMs = 3_000_000, updatedAt = updatedAt),
        )

    @Test
    fun `resume shows a series once, at the episode watched last`() {
        val history =
            listOf(
                episode(seriesId = 7, id = 2, positionMs = 600_000, updatedAt = 10),
                episode(seriesId = 7, id = 3, positionMs = 120_000, updatedAt = 30),
                watched(1, positionMs = 60_000, updatedAt = 20),
            )

        val ids = HomeRows.resume(history, size = 5).map { it.position.contentId }

        assertThat(ids).containsExactly(3L, 1L).inOrder()
    }

    @Test
    fun `a series whose last episode was finished leaves resume, older episodes too`() {
        val history =
            listOf(
                episode(seriesId = 7, id = 2, positionMs = 600_000, updatedAt = 10),
                episode(seriesId = 7, id = 3, positionMs = 2_990_000, updatedAt = 30),
            )

        assertThat(HomeRows.resume(history, size = 5)).isEmpty()
    }

    @Test
    fun `resume keeps what was started and not finished, latest first`() {
        val history =
            listOf(
                watched(1, positionMs = 60_000, updatedAt = 10),
                watched(2, positionMs = 10_000, updatedAt = 30),
                watched(3, positionMs = 5_900_000, updatedAt = 40),
                watched(4, positionMs = 120_000, updatedAt = 20),
            )

        val ids = HomeRows.resume(history, size = 5).map { it.position.contentId }

        assertThat(ids).containsExactly(4L, 1L).inOrder()
        assertThat(HomeRows.resume(history, size = 1)).hasSize(1)
    }

    @Test
    fun `newest mixes movies and series by date, undated ones last`() {
        val titles =
            HomeRows.newest(
                movies = listOf(movie(1, "Vieux", addedAt = 1), movie(2, "Sans date"), movie(3, "Neuf", addedAt = 9)),
                series = listOf(series(4, "Série", updatedAt = 5)),
                size = 3,
            )

        assertThat(titles.map { it.name }).containsExactly("Neuf", "Série", "Vieux").inOrder()
        assertThat(titles[1]).isInstanceOf(Title.OfSeries::class.java)
    }

    @Test
    fun `top rated leaves out unrated content and breaks ties by name`() {
        val titles =
            HomeRows.topRated(
                movies = listOf(movie(1, "Zéro", rating = 0f), movie(2, "Bravo", 8f), movie(3, "Sans note")),
                series = listOf(series(4, "Alpha", 8f), series(5, "Top", 9.1f)),
                size = 10,
            )

        assertThat(titles.map { it.name }).containsExactly("Top", "Alpha", "Bravo").inOrder()
        assertThat(titles.map { it.id }).containsExactly(5L, 4L, 2L).inOrder()
        assertThat(titles.first().posterUrl).isNull()
    }

    private val manyGood = (1..40).map { movie(it.toLong(), "Film $it", rating = 7.5f + it % 25 / 10f) }

    @Test
    fun `the top rated of the day is the same all day, another the next, always sorted by rating`() {
        val monday = HomeRows.topRatedOfTheDay(manyGood, emptyList(), size = 5, day = 20_000)
        val again = HomeRows.topRatedOfTheDay(manyGood, emptyList(), size = 5, day = 20_000)
        val tuesday = HomeRows.topRatedOfTheDay(manyGood, emptyList(), size = 5, day = 20_001)

        assertThat(monday).hasSize(5)
        assertThat(again).isEqualTo(monday)
        assertThat(tuesday).isNotEqualTo(monday)
        assertThat(monday.map { it.rating }).isInOrder(compareByDescending<Float?> { it })
    }

    @Test
    fun `the draw keeps to the 60 best rated, 7,5 and more`() {
        val good = (1..70).map { movie(it.toLong(), "Bon $it", rating = 10f - it / 100f) }
        val fair = (71..80).map { movie(it.toLong(), "Moyen $it", rating = 7f) }

        val drawn = (0L..30L).flatMap { HomeRows.topRatedOfTheDay(good + fair, emptyList(), 5, it) }.map { it.id }

        assertThat(drawn.toSet()).isNotEmpty()
        assertThat(drawn.all { it <= 60 }).isTrue()
    }

    @Test
    fun `with too few very good titles the best ones show, as before`() {
        val titles =
            HomeRows.topRatedOfTheDay(
                movies = listOf(movie(1, "Bravo", 8f), movie(2, "Moyen", 6f), movie(3, "Faible", 5f)),
                series = listOf(series(4, "Alpha", 7.6f)),
                size = 3,
                day = 7,
            )

        assertThat(titles.map { it.name }).containsExactly("Bravo", "Alpha", "Moyen").inOrder()
    }

    @Test
    fun `see all shows the newest titles that come after the row`() {
        val movies = (1L..9L).map { movie(it, "Film $it", addedAt = it) }
        val ranked = HomeRows.newest(movies, emptyList(), size = 5 + HomeRows.PEEK)
        val row = ranked.take(5)

        assertThat(HomeRows.next(row, ranked).map { it.id }).containsExactly(4L, 3L, 2L).inOrder()
    }

    @Test
    fun `see all shows the best rated that the draw of the day left out`() {
        val movies = (1L..20L).map { movie(it, "Film $it", rating = 7.5f + it / 10f) }
        val row = HomeRows.topRatedOfTheDay(movies, emptyList(), size = 5, day = 3)
        val ranked = HomeRows.topRated(movies, emptyList(), HomeRows.TOP_POOL)

        val next = HomeRows.next(row, ranked)

        assertThat(next).hasSize(HomeRows.PEEK)
        assertThat(next).containsNoneIn(row)
        assertThat(next).isInOrder(compareByDescending<Title> { it.rating })
    }
}
