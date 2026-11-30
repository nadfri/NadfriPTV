package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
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
            val episodeId =
                data.database
                    .episodeDao()
                    .insertAll(
                        listOf(
                            EpisodeEntity(
                                0,
                                seriesId,
                                "e1",
                                1,
                                2,
                                "Brume",
                                null,
                                null,
                                "http://example.test/e1.mp4",
                                null,
                                0,
                            ),
                        ),
                    ).single()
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

            val programs = data.catalog.guide(id, ids, from = 150, to = 160).first()

            assertThat(programs).hasSize(1_200)
            assertThat(data.catalog.guide(id, ids, from = 200, to = 300).first()).isEmpty()
        }
}
