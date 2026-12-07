package io.github.nadfri.nadfriptv.core.data

import androidx.paging.testing.asSnapshot
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.sortName
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaybackPositionEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.model.TitleKind
import io.github.nadfri.nadfriptv.core.model.VodSort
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

/** The reads behind Films, Séries, the detail sheets and Favoris. */
@RunWith(RobolectricTestRunner::class)
class VodQueriesTest {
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
        data.database.movieDao().insertAll(
            listOf(
                movie(id, "Zénith", "a", rating = 6f, addedAt = 30),
                movie(id, "Étoile", "a", rating = null, addedAt = 10),
                movie(id, "avant", "b", rating = 8f, addedAt = 20),
            ),
        )
        return data to id
    }

    private fun movie(playlistId: Long, name: String, category: String, rating: Float?, addedAt: Long) =
        MovieEntity(
            playlistId = playlistId,
            remoteId = name,
            name = name,
            categoryRemoteId = category,
            posterUrl = null,
            rating = rating,
            year = null,
            addedAt = addedAt,
            streamUrl = "http://example.test/$name.mp4",
            containerExtension = null,
            contentHash = 0,
            sortName = name.sortName(),
        )

    private suspend fun DataFixture.movieId(name: String) =
        database
            .movieDao()
            .syncKeys(fixtureId())
            .first { it.remoteId == name }
            .id

    private suspend fun DataFixture.fixtureId() =
        playlists.all
            .first()
            .single()
            .id

    @Test
    fun `each sort pages the merged categories in its own order`() =
        runTest {
            val (data, id) = setUp()

            suspend fun names(sort: VodSort) =
                data.vod
                    .movies(id, listOf("a", "b"), sort)
                    .asSnapshot()
                    .map { it.name }

            assertThat(names(VodSort.NEWEST)).containsExactly("Zénith", "avant", "Étoile").inOrder()
            assertThat(names(VodSort.TOP_RATED)).containsExactly("avant", "Zénith", "Étoile").inOrder()
            assertThat(names(VodSort.ALPHABETICAL)).containsExactly("avant", "Étoile", "Zénith").inOrder()
            assertThat(data.vod.count(id, ContentType.MOVIE, listOf("a")).first()).isEqualTo(2)
        }

    @Test
    fun `the chosen sort is remembered per grid`() =
        runTest {
            val (data, _) = setUp()

            data.vod.saveSort(ContentType.SERIES, VodSort.TOP_RATED)

            val stored = data.preferences.preferences.first()
            assertThat(stored.seriesSort).isEqualTo(VodSort.TOP_RATED)
            assertThat(stored.movieSort).isEqualTo(VodSort.NEWEST)
        }

    @Test
    fun `newest titles use playlist dates across categories and stop at the query limit`() =
        runTest {
            val (data, id) = setUp()
            val other = data.playlists.add("Ailleurs", PlaylistConnection.M3uUrl("http://example.test/other.m3u"))
            data.database.movieDao().insertAll(listOf(movie(other, "Autre film", "a", null, addedAt = 90)))
            data.database.seriesDao().insertAll(
                listOf(
                    SeriesEntity(0, id, "new", "Mise à jour", "a", null, null, null, 30, 0),
                    SeriesEntity(0, id, "old", "Plus ancienne", "b", null, null, null, 10, 0),
                    SeriesEntity(0, id, "mid", "Intermédiaire", "b", null, null, null, 20, 0),
                    SeriesEntity(0, other, "external", "Autre série", "a", null, null, null, 90, 0),
                ),
            )

            assertThat(
                data.browse
                    .newestMovies(id, limit = 2)
                    .first()
                    .map { it.name },
            ).containsExactly("Zénith", "avant")
                .inOrder()
            assertThat(
                data.browse
                    .newestSeries(id, limit = 2)
                    .first()
                    .map { it.name },
            ).containsExactly("Mise à jour", "Intermédiaire")
                .inOrder()
        }

    @Test
    fun `similar movies come from the same category, best rated first, without the movie itself`() =
        runTest {
            val (data, _) = setUp()
            val zenith = data.titles.movie(data.movieId("Zénith")).first()!!

            val similar = data.titles.similarMovies(zenith, limit = 5).first()

            assertThat(similar.map { it.name }).containsExactly("Étoile")
        }

    @Test
    fun `favourites are added, listed and removed`() =
        runTest {
            val (data, id) = setUp()
            val avant = data.movieId("avant")

            data.favorites.setFavorite(id, ContentType.MOVIE, avant, favorite = true)

            assertThat(data.favorites.isFavorite(ContentType.MOVIE, avant).first()).isTrue()
            assertThat(
                data.favorites
                    .favorites(id)
                    .first()
                    .movies
                    .map { it.name },
            ).containsExactly("avant")

            data.favorites.setFavorite(id, ContentType.MOVIE, avant, favorite = false)

            assertThat(
                data.favorites
                    .favorites(id)
                    .first()
                    .movies,
            ).isEmpty()
        }

    @Test
    fun `the favorite grids page only the active playlist and type`() =
        runTest {
            val (data, id) = setUp()
            val other = data.playlists.add("Ailleurs", PlaylistConnection.M3uUrl("http://example.test/other.m3u"))
            val external =
                data.database
                    .movieDao()
                    .insertAll(listOf(movie(other, "Externe", "a", null, 1)))
                    .single()
            val series =
                data.database
                    .seriesDao()
                    .insertAll(
                        listOf(SeriesEntity(0, id, "s", "Série préférée", "a", null, null, null, 1, 0)),
                    ).single()
            val movie =
                data.database
                    .movieDao()
                    .syncKeys(id)
                    .first { it.remoteId == "avant" }
                    .id
            data.favorites.setFavorite(id, ContentType.MOVIE, movie, favorite = true)
            data.favorites.setFavorite(id, ContentType.SERIES, series, favorite = true)
            data.favorites.setFavorite(other, ContentType.MOVIE, external, favorite = true)

            assertThat(
                data.favorites
                    .favoriteMovies(id)
                    .asSnapshot()
                    .map { it.name },
            ).containsExactly("avant")
            assertThat(
                data.favorites
                    .favoriteSeries(id)
                    .asSnapshot()
                    .map { it.name },
            ).containsExactly("Série préférée")
            assertThat(data.favorites.favoriteTitleCount(id, TitleKind.MOVIE).first()).isEqualTo(1)
        }

    @Test
    fun `episode positions of one series are read together`() =
        runTest {
            val (data, id) = setUp()
            val seriesId =
                data.database
                    .seriesDao()
                    .insertAll(
                        listOf(SeriesEntity(0, id, "s", "Série", null, null, null, null, null, 0)),
                    ).single()
            val episodeId =
                data.database
                    .episodeDao()
                    .insertAll(
                        listOf(
                            EpisodeEntity(0, seriesId, "e1", 1, 1, "Un", null, null, "http://example.test/e1", null, 0),
                        ),
                    ).single()
            data.database.playbackPositionDao().save(
                PlaybackPositionEntity(ContentType.SERIES, episodeId, positionMs = 10, durationMs = 100, updatedAt = 1),
            )

            val positions = data.titles.episodePositions(seriesId).first()

            assertThat(positions.map { it.contentId }).containsExactly(episodeId)
        }
}
