package io.github.nadfri.nadfriptv.core.database

import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.database.dao.EpisodeNumber
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.FavoriteEntity
import io.github.nadfri.nadfriptv.core.database.entity.NewEpisodesEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaybackPositionEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaylistEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesDetailsEntity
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

@RunWith(RobolectricTestRunner::class)
class CatalogDatabaseTest {
    private lateinit var database: CatalogDatabase

    @Before
    fun setUp() {
        database = CatalogDatabase.create(ApplicationProvider.getApplicationContext(), name = null)
    }

    @After
    fun tearDown() = database.close()

    private suspend fun playlist() =
        database.playlistDao().insert(PlaylistEntity(name = "Maison", kind = PlaylistKind.XTREAM, createdAt = 1))

    private fun channel(playlistId: Long, remoteId: String, name: String, number: Int? = null) =
        ChannelEntity(
            playlistId = playlistId,
            remoteId = remoteId,
            name = name,
            number = number,
            logoUrl = null,
            categoryRemoteId = "1",
            epgChannelId = null,
            streamUrl = null,
            containerExtension = null,
            contentHash = 0,
        )

    private suspend fun searchChannels(playlistId: Long, query: String, limit: Int) =
        database.searchDao().channels(playlistId, query, start = "%", wordStart = "%", limit = limit)

    @Test
    fun `search ignores accents and case and matches word prefixes`() =
        runTest {
            val playlistId = playlist()
            val dao = database.channelDao()
            val ids = dao.insertAll(listOf(channel(playlistId, "1", "Télé Matin"), channel(playlistId, "2", "Sport")))
            dao.addToSearch(ids)

            val found = searchChannels(playlistId, FtsQuery.from("tele mat")!!, limit = 10)

            assertThat(found.map { it.name }).containsExactly("Télé Matin")
        }

    @Test
    fun `a rebuilt index finds every row of the playlist`() =
        runTest {
            val playlistId = playlist()
            val dao = database.channelDao()
            dao.insertAll((1..50).map { channel(playlistId, "$it", "Chaîne $it") })

            dao.rebuildSearch(playlistId)

            assertThat(searchChannels(playlistId, "chaine*", limit = 100)).hasSize(50)
        }

    @Test
    fun `sync keys give the id and hash of each row`() =
        runTest {
            val playlistId = playlist()
            val dao = database.channelDao()
            val ids = dao.insertAll(listOf(channel(playlistId, "a", "A").copy(contentHash = 42)))

            assertThat(dao.syncKeys(playlistId).single().let { Triple(it.id, it.remoteId, it.contentHash) })
                .isEqualTo(Triple(ids.single(), "a", 42))
        }

    @Test
    fun `channels are ordered by number, unnumbered ones last`() =
        runTest {
            val playlistId = playlist()
            val dao = database.channelDao()
            dao.insertAll(
                listOf(
                    channel(playlistId, "x", "X"),
                    channel(playlistId, "b", "B", 2),
                    channel(playlistId, "a", "A", 1),
                ),
            )

            val names = dao.observeByCategory(playlistId, "1").first().map { it.name }

            assertThat(names).containsExactly("A", "B", "X").inOrder()
        }

    @Test
    fun `deleting a playlist removes its catalogue, episodes and search rows`() =
        runTest {
            val playlistId = playlist()
            val channelIds = database.channelDao().insertAll(listOf(channel(playlistId, "1", "Info")))
            database.channelDao().addToSearch(channelIds)
            val seriesId =
                database
                    .seriesDao()
                    .insertAll(
                        listOf(SeriesEntity(0, playlistId, "s", "Série", null, null, null, null, null, 0)),
                    ).single()
            database.episodeDao().insertAll(
                listOf(EpisodeEntity(0, seriesId, "e", 1, 1, "E1", null, null, null, null, 0)),
            )

            database.playlistDao().delete(playlistId)

            assertThat(database.channelDao().count(playlistId)).isEqualTo(0)
            assertThat(database.episodeDao().observeForSeries(seriesId).first()).isEmpty()
            assertThat(searchChannels(playlistId, "info*", 10)).isEmpty()
        }

    private suspend fun series(playlistId: Long, remoteId: String) =
        database
            .seriesDao()
            .insertAll(
                listOf(SeriesEntity(0, playlistId, remoteId, "Série $remoteId", null, null, null, null, null, 0)),
            ).single()

    private suspend fun episode(seriesId: Long, season: Int, number: Int) =
        database
            .episodeDao()
            .insertAll(
                listOf(
                    EpisodeEntity(
                        0,
                        seriesId,
                        "$seriesId-$season-$number",
                        season,
                        number,
                        "É",
                        null,
                        null,
                        null,
                        null,
                        0,
                    ),
                ),
            ).single()

    @Test
    fun `the followed series are those kept in Favoris or with an episode started`() =
        runTest {
            val playlistId = playlist()
            val kept = series(playlistId, "kept")
            val started = series(playlistId, "started")
            series(playlistId, "other")
            database.favoriteDao().add(FavoriteEntity(ContentType.SERIES, kept, playlistId, addedAt = 1))
            val episodeId = episode(started, 1, 1)
            database.playbackPositionDao().save(
                PlaybackPositionEntity(ContentType.SERIES, episodeId, 60_000, 600_000, updatedAt = 1),
            )

            assertThat(database.seriesDao().followedIds(playlistId, 10)).containsExactly(kept, started)
            assertThat(database.episodeDao().numbersOfSeries(started)).containsExactly(EpisodeNumber(1, 1))
        }

    @Test
    fun `new episodes are read per playlist and removed with their series`() =
        runTest {
            val playlistId = playlist()
            val seriesId = series(playlistId, "s")
            val dao = database.newEpisodesDao()
            dao.save(NewEpisodesEntity(seriesId, "1:5", "1", detectedAt = 1))

            assertThat(dao.observeForPlaylist(playlistId).first().map { it.seriesId }).containsExactly(seriesId)
            database.playlistDao().delete(playlistId)
            assertThat(dao.get(seriesId)).isNull()
        }

    @Test
    fun `a playback position is replaced, not duplicated`() =
        runTest {
            val dao = database.playbackPositionDao()
            dao.save(
                PlaybackPositionEntity(ContentType.MOVIE, 7, positionMs = 1_000, durationMs = 10_000, updatedAt = 1),
            )
            dao.save(
                PlaybackPositionEntity(ContentType.MOVIE, 7, positionMs = 5_000, durationMs = 10_000, updatedAt = 2),
            )

            assertThat(dao.get(ContentType.MOVIE, 7)?.positionMs).isEqualTo(5_000)
            assertThat(dao.observeRecent(10).first()).hasSize(1)
        }

    @Test
    fun `the positions of one kind of content are read together`() =
        runTest {
            val dao = database.playbackPositionDao()
            dao.save(PlaybackPositionEntity(ContentType.MOVIE, 7, 60_000, 600_000, updatedAt = 1))
            dao.save(PlaybackPositionEntity(ContentType.MOVIE, 8, 90_000, 600_000, updatedAt = 2))
            dao.save(PlaybackPositionEntity(ContentType.SERIES, 9, 60_000, 600_000, updatedAt = 3))

            assertThat(dao.observeOfType(ContentType.MOVIE).first().map { it.contentId }).containsExactly(7L, 8L)
        }

    @Test
    fun `a sheet is kept per series, replaced when opened again, and removed with the series`() =
        runTest {
            val playlistId = playlist()
            val dao = database.seriesDao()
            val seriesId =
                dao
                    .insertAll(
                        listOf(SeriesEntity(0, playlistId, "s", "Série", null, null, null, null, null, 0)),
                    ).single()
            dao.saveDetails(SeriesDetailsEntity(seriesId, "Avant", null, null, null, "http://img.test/1.jpg"))
            dao.saveDetails(SeriesDetailsEntity(seriesId, "Après", null, null, null, "http://img.test/2.jpg"))

            assertThat(dao.details(seriesId)?.plot).isEqualTo("Après")

            dao.deleteByIds(listOf(seriesId))
            assertThat(dao.details(seriesId)).isNull()
        }
}
