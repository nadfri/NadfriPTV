package io.github.nadfri.nadfriptv.core.database

import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaybackPositionEntity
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

/** « Vus récemment » of Films, Séries and TV en direct, read from the playback positions. */
@RunWith(RobolectricTestRunner::class)
class RecentlyWatchedQueriesTest {
    private lateinit var database: CatalogDatabase
    private var playlistId = 0L
    private var otherPlaylistId = 0L

    @Before
    fun setUp() =
        runTest {
            database = CatalogDatabase.create(ApplicationProvider.getApplicationContext(), name = null)
            playlistId =
                database.playlistDao().insert(
                    PlaylistEntity(name = "Maison", kind = PlaylistKind.XTREAM, createdAt = 1),
                )
            otherPlaylistId =
                database.playlistDao().insert(
                    PlaylistEntity(name = "Ailleurs", kind = PlaylistKind.M3U_URL, createdAt = 2),
                )
        }

    @After
    fun tearDown() = database.close()

    private suspend fun watched(type: ContentType, id: Long, at: Long) =
        database.playbackPositionDao().save(
            PlaybackPositionEntity(type, id, positionMs = 0, durationMs = 0, updatedAt = at),
        )

    @Test
    fun `films played lately come latest first, from this playlist only`() =
        runTest {
            val ids =
                database.movieDao().insertAll(
                    listOf(movie("1"), movie("2"), movie("3"), movie("4", playlist = otherPlaylistId)),
                )
            val (first, second, never) = ids
            val elsewhere = ids.last()
            watched(ContentType.MOVIE, first, at = 10)
            watched(ContentType.MOVIE, second, at = 20)
            watched(ContentType.MOVIE, elsewhere, at = 30)

            val recent = database.movieDao().observeRecentlyWatched(playlistId, limit = 10).first()

            assertThat(recent.map { it.id }).containsExactly(second, first).inOrder()
            assertThat(recent.map { it.id }).doesNotContain(never)
        }

    @Test
    fun `a series is listed once, by its latest episode played`() =
        runTest {
            val (lost, found) = database.seriesDao().insertAll(listOf(series("1"), series("2")))
            val (lostOne, lostTwo, foundOne) =
                database.episodeDao().insertAll(listOf(episode(lost, 1), episode(lost, 2), episode(found, 1)))
            watched(ContentType.SERIES, lostOne, at = 10)
            watched(ContentType.SERIES, foundOne, at = 20)
            watched(ContentType.SERIES, lostTwo, at = 30)

            val recent = database.seriesDao().observeRecentlyWatched(playlistId, limit = 10).first()

            assertThat(recent.map { it.id }).containsExactly(lost, found).inOrder()
        }

    @Test
    fun `channels watched lately come latest first, without crowding out films and episodes`() =
        runTest {
            val (sport, news) = database.channelDao().insertAll(listOf(channel("1"), channel("2")))
            val film = database.movieDao().insertAll(listOf(movie("1"))).single()
            watched(ContentType.MOVIE, film, at = 5)
            watched(ContentType.LIVE, sport, at = 10)
            watched(ContentType.LIVE, news, at = 20)

            val recent = database.channelDao().observeRecentlyWatched(playlistId, limit = 10).first()

            assertThat(recent.map { it.id }).containsExactly(news, sport).inOrder()
            assertThat(
                database
                    .playbackPositionDao()
                    .observeRecent(limit = 10)
                    .first()
                    .map { it.contentId },
            ).containsExactly(film)
        }

    private fun movie(remoteId: String, playlist: Long = playlistId) =
        MovieEntity(
            playlistId = playlist,
            remoteId = remoteId,
            name = "Film $remoteId",
            categoryRemoteId = "a",
            posterUrl = null,
            rating = null,
            year = null,
            addedAt = null,
            streamUrl = null,
            containerExtension = null,
            contentHash = 0,
            sortName = "film $remoteId",
        )

    private fun series(remoteId: String) =
        SeriesEntity(
            playlistId = playlistId,
            remoteId = remoteId,
            name = "Série $remoteId",
            categoryRemoteId = "s",
            posterUrl = null,
            rating = null,
            year = null,
            lastModifiedAt = null,
            contentHash = 0,
        )

    private fun episode(seriesId: Long, number: Int) =
        EpisodeEntity(
            seriesId = seriesId,
            remoteId = "$seriesId-$number",
            season = 1,
            number = number,
            title = "",
            durationSeconds = null,
            plot = null,
            streamUrl = null,
            containerExtension = null,
            contentHash = 0,
        )

    private fun channel(remoteId: String) =
        ChannelEntity(
            playlistId = playlistId,
            remoteId = remoteId,
            name = "Chaîne $remoteId",
            number = null,
            logoUrl = null,
            categoryRemoteId = "c",
            epgChannelId = null,
            streamUrl = null,
            containerExtension = null,
            contentHash = 0,
        )
}
