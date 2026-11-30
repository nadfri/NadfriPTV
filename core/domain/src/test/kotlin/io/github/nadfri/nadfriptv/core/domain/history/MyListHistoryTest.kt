package io.github.nadfri.nadfriptv.core.domain.history

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import org.junit.Test

class MyListHistoryTest {
    private val stream = StreamLocator.Direct("http://example.test/v")
    private val series = Series(7, 1, "Les Veilleurs", null, null, null, null, null)

    private fun movie(id: Long, updatedAt: Long, at: Long = 60_000) =
        HistoryEntry.MovieEntry(
            Movie(id, 1, "Film $id", null, null, null, null, null, stream),
            PlaybackPosition(ContentType.MOVIE, id, at, 6_000_000, updatedAt),
        )

    private fun episode(id: Long, updatedAt: Long) =
        HistoryEntry.EpisodeEntry(
            series,
            Episode(id, series.id, 1, id.toInt(), "É$id", 3_000, null, stream),
            PlaybackPosition(ContentType.SERIES, id, 60_000, 3_000_000, updatedAt),
        )

    @Test
    fun `a series shows once, with its latest episode, latest played first`() {
        val history = MyListHistory.of(listOf(episode(1, 10), movie(5, 20), episode(2, 30)), size = 10)

        assertThat(history.map { it.position.contentId }).containsExactly(2L, 5L).inOrder()
    }

    @Test
    fun `watched titles stay in the history`() {
        val history = MyListHistory.of(listOf(movie(5, 20, at = 6_000_000)), size = 10)

        assertThat(history).hasSize(1)
    }

    @Test
    fun `the history is cut to its size`() {
        val history = MyListHistory.of((1L..5L).map { movie(it, it) }, size = 3)

        assertThat(history.map { it.position.contentId }).containsExactly(5L, 4L, 3L).inOrder()
    }
}
