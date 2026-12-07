package io.github.nadfri.nadfriptv.core.database

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.SeasonCount
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.FavoriteEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaylistEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The category grids of Films and Séries, and Favoris. */
@RunWith(RobolectricTestRunner::class)
class VodQueriesTest {
    private lateinit var database: CatalogDatabase
    private var playlistId = 0L

    @Before
    fun setUp() =
        runTest {
            database = CatalogDatabase.create(ApplicationProvider.getApplicationContext(), name = null)
            playlistId =
                database.playlistDao().insert(
                    PlaylistEntity(name = "Maison", kind = PlaylistKind.XTREAM, createdAt = 1),
                )
            database.movieDao().insertAll(
                listOf(
                    movie("1", "Zénith", category = "a", rating = 6f, addedAt = 30),
                    movie("2", "Étoile", category = "a", rating = null, addedAt = 10),
                    movie("3", "avant", category = "b", rating = 8f, addedAt = null),
                    movie("4", "Autre catégorie", category = "c", rating = 9f, addedAt = 50),
                ),
            )
        }

    @After
    fun tearDown() = database.close()

    private fun movie(remoteId: String, name: String, category: String, rating: Float?, addedAt: Long?) =
        MovieEntity(
            playlistId = playlistId,
            remoteId = remoteId,
            name = name,
            categoryRemoteId = category,
            posterUrl = null,
            rating = rating,
            year = null,
            addedAt = addedAt,
            streamUrl = null,
            containerExtension = null,
            contentHash = 0,
            sortName = name.lowercase().replace("é", "e"),
        )

    private suspend fun names(source: PagingSource<Int, MovieEntity>): List<String> {
        val page = TestPager(PagingConfig(pageSize = 10), source).refresh() as PagingSource.LoadResult.Page
        return page.data.map { it.name }
    }

    private fun series(remoteId: String, playlist: Long = playlistId) =
        SeriesEntity(
            playlistId = playlist,
            remoteId = remoteId,
            name = "Série $remoteId",
            categoryRemoteId = "s",
            posterUrl = null,
            rating = null,
            year = null,
            lastModifiedAt = null,
            contentHash = 0,
        )

    private fun episode(seriesId: Long, season: Int, number: Int) =
        EpisodeEntity(
            seriesId = seriesId,
            remoteId = "$seriesId-$season-$number",
            season = season,
            number = number,
            title = "",
            durationSeconds = null,
            plot = null,
            streamUrl = null,
            containerExtension = null,
            contentHash = 0,
        )

    @Test
    fun `seasons are counted for the series whose episodes are kept, specials aside`() =
        runTest {
            val other =
                database.playlistDao().insert(
                    PlaylistEntity(name = "Ailleurs", kind = PlaylistKind.M3U_URL, createdAt = 2),
                )
            val (opened, neverOpened, elsewhere) =
                database.seriesDao().insertAll(listOf(series("1"), series("2"), series("3", playlist = other)))
            database.episodeDao().insertAll(
                listOf(
                    episode(opened, 0, 1),
                    episode(opened, 1, 1),
                    episode(opened, 1, 2),
                    episode(opened, 2, 1),
                    episode(elsewhere, 1, 1),
                ),
            )

            val counts = database.seriesDao().observeSeasonCounts(playlistId).first()

            assertThat(counts).containsExactly(SeasonCount(opened, 2))
            assertThat(counts.map { it.seriesId }).doesNotContain(neverOpened)
        }

    @Test
    fun `newest first, merged categories together, undated last`() =
        runTest {
            val names = names(database.movieDao().pageNewest(playlistId, listOf("a", "b")))

            assertThat(names).containsExactly("Zénith", "Étoile", "avant").inOrder()
        }

    @Test
    fun `newest first in a merged category reads the category index, not the whole playlist`() {
        assertThat(plan(MovieDao.PAGE_NEWEST)).contains("index_movies_playlistId_categoryRemoteId_addedAt")
        assertThat(plan(SeriesDao.PAGE_NEWEST)).contains("index_series_playlistId_categoryRemoteId_lastModifiedAt")
    }

    /** SQLite's plan for [sql] on a category merged from two. */
    private fun plan(sql: String): String {
        val bound = sql.replace(":playlistId", "?").replace(":categoryRemoteIds", "?, ?")
        database.openHelper.readableDatabase
            .query("EXPLAIN QUERY PLAN $bound", arrayOf<Any>(playlistId, "a", "b"))
            .use { cursor ->
                return buildString { while (cursor.moveToNext()) appendLine(cursor.getString(cursor.columnCount - 1)) }
            }
    }

    @Test
    fun `best rated first, unrated last`() =
        runTest {
            val names = names(database.movieDao().pageTopRated(playlistId, listOf("a", "b")))

            assertThat(names).containsExactly("avant", "Zénith", "Étoile").inOrder()
        }

    @Test
    fun `every category at once, newest first or best rated without the unrated`() =
        runTest {
            database.movieDao().insertAll(
                listOf(movie("9", "Ailleurs", category = "a", rating = 7f, addedAt = 5)).map {
                    it.copy(
                        playlistId =
                            database.playlistDao().insert(
                                PlaylistEntity(name = "Autre", kind = PlaylistKind.XTREAM, createdAt = 2),
                            ),
                    )
                },
            )

            assertThat(names(database.movieDao().pageAllNewest(playlistId)))
                .containsExactly("Autre catégorie", "Zénith", "Étoile", "avant")
                .inOrder()
            assertThat(names(database.movieDao().pageAllTopRated(playlistId)))
                .containsExactly("Autre catégorie", "avant", "Zénith")
                .inOrder()
            // What the « Voir tout » cards of Home count: the same lists, in full.
            assertThat(database.movieDao().observeTotal(playlistId).first()).isEqualTo(4)
            assertThat(database.movieDao().observeRatedTotal(playlistId).first()).isEqualTo(3)
        }

    @Test
    fun `every series at once is counted, and the rated ones`() =
        runTest {
            database.seriesDao().insertAll(
                listOf(series("1").copy(rating = 8f), series("2").copy(rating = 0f), series("3").copy(rating = null)),
            )

            assertThat(database.seriesDao().observeTotal(playlistId).first()).isEqualTo(3)
            assertThat(database.seriesDao().observeRatedTotal(playlistId).first()).isEqualTo(1)
        }

    @Test
    fun `a to z ignores accents and case`() =
        runTest {
            val names = names(database.movieDao().pageAlphabetical(playlistId, listOf("a", "b")))

            assertThat(names).containsExactly("avant", "Étoile", "Zénith").inOrder()
        }

    @Test
    fun `the count covers every merged category`() =
        runTest {
            assertThat(database.movieDao().observeCount(playlistId, listOf("a", "b")).first()).isEqualTo(3)
        }

    @Test
    fun `favourites list the latest addition first and can be removed`() =
        runTest {
            val ids = database.movieDao().syncKeys(playlistId).associate { it.remoteId to it.id }
            val dao = database.favoriteDao()
            dao.add(FavoriteEntity(ContentType.MOVIE, ids.getValue("1"), playlistId, addedAt = 1))
            dao.add(FavoriteEntity(ContentType.MOVIE, ids.getValue("3"), playlistId, addedAt = 2))

            assertThat(
                dao.observeMovies(playlistId).first().map { it.name },
            ).containsExactly("avant", "Zénith").inOrder()
            assertThat(dao.observeIsFavorite(ContentType.MOVIE, ids.getValue("1")).first()).isTrue()
            assertThat(dao.observeIds(playlistId, ContentType.MOVIE).first())
                .containsExactly(ids.getValue("1"), ids.getValue("3"))
            assertThat(dao.observeIds(playlistId, ContentType.SERIES).first()).isEmpty()

            dao.remove(ContentType.MOVIE, ids.getValue("1"))

            assertThat(dao.observeIsFavorite(ContentType.MOVIE, ids.getValue("1")).first()).isFalse()
        }

    @Test
    fun `a favourite whose movie left the catalogue disappears from the list`() =
        runTest {
            val id =
                database
                    .movieDao()
                    .syncKeys(playlistId)
                    .first { it.remoteId == "1" }
                    .id
            database.favoriteDao().add(FavoriteEntity(ContentType.MOVIE, id, playlistId, addedAt = 1))

            database.movieDao().deleteByIds(listOf(id))

            assertThat(database.favoriteDao().observeMovies(playlistId).first()).isEmpty()
        }
}
