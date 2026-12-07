package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.SeeAllCounts
import io.github.nadfri.nadfriptv.core.database.entity.EpgProgramEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaybackPositionEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.testing.testDispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The reads behind Home (rows, « Continuer à regarder ») and the TV guide. */
@RunWith(RobolectricTestRunner::class)
class BrowseQueriesTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var fixture: DataFixture? = null

    @After
    fun tearDown() {
        fixture?.close()
    }

    private suspend fun TestScope.setUp(): Pair<DataFixture, Long> {
        val data = DataFixture(backgroundScope, folder.root, testDispatchers(testScheduler)).also { fixture = it }
        val id = data.playlists.add("Maison", PlaylistConnection.M3uUrl("http://example.test/list.m3u"))
        return data to id
    }

    private fun movie(playlistId: Long, name: String, rating: Float?, addedAt: Long? = null) =
        MovieEntity(
            playlistId = playlistId,
            remoteId = name,
            name = name,
            categoryRemoteId = null,
            posterUrl = null,
            rating = rating,
            year = null,
            addedAt = addedAt,
            streamUrl = "http://example.test/$name.mp4",
            containerExtension = null,
            contentHash = 0,
        )

    private fun series(playlistId: Long, name: String, rating: Float?, updatedAt: Long?) =
        SeriesEntity(
            playlistId = playlistId,
            remoteId = name,
            name = name,
            categoryRemoteId = null,
            posterUrl = null,
            rating = rating,
            year = null,
            lastModifiedAt = updatedAt,
            contentHash = 0,
        )

    private suspend fun DataFixture.addEpisode(seriesId: Long, title: String): Long =
        database
            .episodeDao()
            .insertAll(
                listOf(
                    EpisodeEntity(
                        id = 0,
                        seriesId = seriesId,
                        remoteId = "e1",
                        season = 1,
                        number = 2,
                        title = title,
                        durationSeconds = null,
                        plot = null,
                        streamUrl = "http://example.test/e1.mp4",
                        containerExtension = null,
                        contentHash = 0,
                    ),
                ),
            ).single()

    @Test
    fun `top rated rows leave out unrated content, best first`() =
        runTest {
            val (data, id) = setUp()
            data.database.movieDao().insertAll(
                listOf(
                    movie(id, "Moyen", 6.1f),
                    movie(id, "Sans note", null),
                    movie(id, "Zéro", 0f),
                    movie(id, "Top", 8.4f),
                ),
            )
            data.database.seriesDao().insertAll(
                listOf(series(id, "Ancienne", 9f, updatedAt = 1), series(id, "Récente", null, updatedAt = 5)),
            )

            assertThat(
                data.catalog
                    .topRatedMovies(id, 10)
                    .first()
                    .map { it.name },
            ).containsExactly("Top", "Moyen").inOrder()
            assertThat(
                data.catalog
                    .topRatedSeries(id, 10)
                    .first()
                    .map { it.name },
            ).containsExactly("Ancienne")
            assertThat(
                data.catalog
                    .recentlyUpdatedSeries(id, 10)
                    .first()
                    .map { it.name },
            ).containsExactly("Récente", "Ancienne")
                .inOrder()
        }

    @Test
    fun `history joins positions to movies and episodes and skips what left the catalogue`() =
        runTest {
            val (data, id) = setUp()
            val other = data.playlists.add("Ailleurs", PlaylistConnection.M3uUrl("http://example.test/b.m3u"))
            val (movieId, otherMovieId) =
                data.database.movieDao().insertAll(
                    listOf(movie(id, "Film", 7f), movie(other, "Autre", 7f)),
                )
            val seriesId =
                data.database
                    .seriesDao()
                    .insertAll(listOf(series(id, "Série", 8f, 1)))
                    .single()
            val episodeId = data.addEpisode(seriesId, title = "Brume")
            val positions = data.database.playbackPositionDao()
            positions.save(PlaybackPositionEntity(ContentType.MOVIE, movieId, 60_000, 6_000_000, updatedAt = 10))
            positions.save(PlaybackPositionEntity(ContentType.SERIES, episodeId, 60_000, 3_000_000, updatedAt = 20))
            positions.save(PlaybackPositionEntity(ContentType.MOVIE, otherMovieId, 60_000, 6_000_000, updatedAt = 30))
            positions.save(PlaybackPositionEntity(ContentType.MOVIE, 999, 60_000, 6_000_000, updatedAt = 40))

            val history = data.history.recent(id).first()

            assertThat(
                history.map {
                    it::class
                },
            ).containsExactly(HistoryEntry.EpisodeEntry::class, HistoryEntry.MovieEntry::class).inOrder()
            val episode = history.first() as HistoryEntry.EpisodeEntry
            assertThat(episode.series.name).isEqualTo("Série")
            assertThat(episode.episode.title).isEqualTo("Brume")
        }

    @Test
    fun `the guide of a long channel list is read in several queries`() =
        runTest {
            val (data, id) = setUp()
            val ids = (0 until 1_200).map { "ch$it.fr" }
            data.database.epgDao().insertAll(
                ids.map {
                    EpgProgramEntity(
                        playlistId = id,
                        epgChannelId = it,
                        startAt = 100,
                        endAt = 200,
                        title = it,
                        description = null,
                    )
                },
            )

            val programs = data.browse.guide(id, ids, from = 150, to = 160).first()

            assertThat(programs).hasSize(1_200)
            assertThat(data.browse.guide(id, ids, from = 200, to = 300).first()).isEmpty()
        }

    @Test
    fun `the session follows the active playlist and its syncs`() =
        runTest {
            val (data, id) = setUp()
            assertThat(data.browse.session.first()).isNull()

            data.preferences.update { it.copy(activePlaylistId = id) }
            val session = data.browse.session.first()

            assertThat(session?.playlist?.name).isEqualTo("Maison")
            assertThat(session?.preferences?.activePlaylistId).isEqualTo(id)
        }

    @Test
    fun `home content gathers every row of the playlist`() =
        runTest {
            val (data, id) = setUp()
            data.database.movieDao().insertAll(
                listOf(movie(id, "Ancien", 5f, addedAt = 1), movie(id, "Nouveau", 9f, addedAt = 9)),
            )
            data.database.seriesDao().insertAll(listOf(series(id, "Série", 7f, updatedAt = 3)))

            val home = data.browse.home(id, rowSize = 1).first()

            // A few beyond the row: the next posters, piled on its « Voir tout » card.
            assertThat(home.newMovies.map { it.name }).containsExactly("Nouveau", "Ancien").inOrder()
            // The best rated are read beyond one row: Home draws its row of the day among them.
            assertThat(home.topMovies.map { it.name }).containsExactly("Nouveau", "Ancien").inOrder()
            assertThat(home.newSeries.map { it.name }).containsExactly("Série")
            assertThat(home.topSeries.map { it.name }).containsExactly("Série")
            assertThat(home.history).isEmpty()
            assertThat(home.seeAll).isEqualTo(SeeAllCounts(movies = 2, ratedMovies = 2, series = 1, ratedSeries = 1))
        }
}
