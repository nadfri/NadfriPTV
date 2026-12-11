package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.NewTitleIds
import io.github.nadfri.nadfriptv.core.data.sync.SyncCounts
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.domain.title.NewTitle
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.testing.CatalogGenerator
import io.github.nadfri.nadfriptv.core.testing.TestResources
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

@RunWith(RobolectricTestRunner::class)
class XtreamSyncTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var fixture: DataFixture? = null

    @After
    fun tearDown() {
        fixture?.close()
    }

    private suspend fun TestScope.setUp(live: Int = 30, movies: Int = 20, series: Int = 10): Pair<DataFixture, Long> {
        val data = DataFixture(backgroundScope, folder.root, testDispatchers(testScheduler)).also { fixture = it }
        data.answer("/player_api.php", TestResources.text("xtream/auth_ok.json"))
        data.answer("get_live_categories", CatalogGenerator.xtreamCategories("Live"))
        data.answer("get_vod_categories", CatalogGenerator.xtreamCategories("Films"))
        data.answer("get_series_categories", CatalogGenerator.xtreamCategories("Séries"))
        data.answer("get_live_streams", CatalogGenerator.xtreamLiveStreams(live))
        data.answer("get_vod_streams", CatalogGenerator.xtreamMovies(movies))
        data.answer("get_series", CatalogGenerator.xtreamSeries(series))
        val id = data.playlists.add("Maison", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))
        return data to id
    }

    @Test
    fun `a first sync imports everything and builds the search index`() =
        runTest {
            val (data, playlistId) = setUp()

            val report = data.syncer.sync(playlistId)

            assertThat(report.channels).isEqualTo(SyncCounts(added = 30))
            assertThat(report.movies).isEqualTo(SyncCounts(added = 20))
            assertThat(report.series).isEqualTo(SyncCounts(added = 10))
            assertThat(report.news).isNull()
            assertThat(data.catalog.categories(playlistId, ContentType.LIVE).first()).hasSize(40)
            assertThat(
                data.searchChannels(playlistId, "chaine 7"),
            ).containsExactly("Chaîne 7 4K")
            assertThat(
                data.playlists.all
                    .first()
                    .single()
                    .lastSyncAt,
            ).isEqualTo(1_000L)
        }

    @Test
    fun `updating the films alone leaves the channels and series as they are`() =
        runTest {
            val (data, playlistId) = setUp()
            data.syncer.sync(playlistId)
            data.answer("get_live_streams", CatalogGenerator.xtreamLiveStreams(5))
            data.answer("get_vod_streams", CatalogGenerator.xtreamMovies(15))

            val report = data.syncer.sync(playlistId, only = ContentType.MOVIE)

            assertThat(report.movies).isEqualTo(SyncCounts(removed = 5, unchanged = 15))
            assertThat(report.channels).isEqualTo(SyncCounts())
            assertThat(report.series).isEqualTo(SyncCounts())
            assertThat(data.searchChannels(playlistId, "chaine 7")).containsExactly("Chaîne 7 4K")
            val playlist =
                data.playlists.all
                    .first()
                    .single()
            assertThat(playlist.typeSyncAt.keys).containsExactly(ContentType.MOVIE)
        }

    @Test
    fun `an unchanged catalogue writes nothing and keeps the row ids`() =
        runTest {
            val (data, playlistId) = setUp()
            data.syncer.sync(playlistId)
            val idsBefore =
                data.catalog
                    .channels(playlistId, "3")
                    .first()
                    .map { it.id }

            val report = data.syncer.sync(playlistId)

            assertThat(report.channels).isEqualTo(SyncCounts(unchanged = 30))
            assertThat(report.movies).isEqualTo(SyncCounts(unchanged = 20))
            assertThat(
                data.catalog
                    .channels(playlistId, "3")
                    .first()
                    .map { it.id },
            ).isEqualTo(idsBefore)
        }

    @Test
    fun `only added, changed and removed entries are written`() =
        runTest {
            val (data, playlistId) = setUp(live = 3)
            data.syncer.sync(playlistId)
            data.answer(
                "get_live_streams",
                """[{"stream_id":0,"name":"Chaîne 0 SD","num":0,"stream_icon":"http://img.example.test/0.png",
            "epg_channel_id":"ch0.fr","category_id":"0"},
            {"stream_id":1,"name":"Télé Nouvelle","num":1,"category_id":"1"},
            {"stream_id":9,"name":"Arrivée","num":9,"category_id":"1"}]""",
            )

            val report = data.syncer.sync(playlistId)

            assertThat(report.channels).isEqualTo(SyncCounts(added = 1, updated = 1, removed = 1, unchanged = 1))
            assertThat(
                data.searchChannels(playlistId, "tele nouv"),
            ).containsExactly("Télé Nouvelle")
            assertThat(data.searchChannels(playlistId, "arrivee")).hasSize(1)
            assertThat(data.searchChannels(playlistId, "chaine 2")).isEmpty()
        }

    @Test
    fun `Nouveau is what an update brings, never the first load, and lasts a week`() =
        runTest {
            val (data, playlistId) = setUp(movies = 2, series = 1)
            data.syncer.sync(playlistId)
            assertThat(data.newTitles.all(playlistId).first()).isEqualTo(NewTitleIds())

            data.answer("get_vod_streams", CatalogGenerator.xtreamMovies(3))
            data.answer("get_series", CatalogGenerator.xtreamSeries(2))
            data.now += 1_000
            assertThat(data.syncer.sync(playlistId).news).isEqualTo(SyncNews(movies = 1, series = 1))

            val fresh = data.newTitles.all(playlistId).first()
            assertThat(fresh.movies).hasSize(1)
            assertThat(fresh.series).hasSize(1)
            val added =
                data.database
                    .movieDao()
                    .syncKeys(playlistId)
                    .single { it.remoteId == "2" }
                    .id
            assertThat(fresh.movies).containsExactly(added)

            data.now += NewTitle.WINDOW_MS + 1
            data.syncer.sync(playlistId)
            assertThat(data.newTitles.all(playlistId).first()).isEqualTo(NewTitleIds())
        }

    @Test
    fun `a failed download keeps the previous catalogue`() =
        runTest {
            val (data, playlistId) = setUp()
            data.syncer.sync(playlistId)
            data.answer("get_vod_streams", "", code = 500)

            val failure = runCatching { data.syncer.sync(playlistId) }.exceptionOrNull()

            assertThat(failure).isInstanceOf(CatalogException.HttpError::class.java)
            assertThat(data.database.movieDao().count(playlistId)).isEqualTo(20)
        }

    @Test
    fun `refused credentials stop the sync before anything is written`() =
        runTest {
            val (data, playlistId) = setUp()
            data.answer("/player_api.php", TestResources.text("xtream/auth_refused.json"))

            val failure = runCatching { data.syncer.sync(playlistId) }.exceptionOrNull()

            assertThat(failure).isInstanceOf(CatalogException.InvalidCredentials::class.java)
            assertThat(data.database.channelDao().count(playlistId)).isEqualTo(0)
        }

    @Test
    fun `episodes are loaded on demand and compared with the known ones`() =
        runTest {
            val (data, playlistId) = setUp(series = 1)
            data.syncer.sync(playlistId)
            data.answer("get_series_info", TestResources.text("xtream/series_info.json"))
            val seriesId =
                data.database
                    .seriesDao()
                    .syncKeys(playlistId)
                    .single()
                    .id

            val first = data.syncer.syncEpisodes(seriesId)
            val second = data.syncer.syncEpisodes(seriesId)

            assertThat(first.counts).isEqualTo(SyncCounts(added = 3))
            assertThat(second.counts).isEqualTo(SyncCounts(unchanged = 3))
            assertThat(first.details?.genre).isEqualTo("Drame")
            assertThat(
                data.catalog
                    .episodes(seriesId)
                    .first()
                    .map { it.season to it.number },
            ).containsExactly(1 to 1, 1 to 2, 2 to 1)
                .inOrder()
        }

    private suspend fun DataFixture.loadedSeries(playlistId: Long): Long {
        syncer.sync(playlistId)
        answer("get_series_info", TestResources.text("xtream/series_info.json"))
        val seriesId =
            database
                .seriesDao()
                .syncKeys(playlistId)
                .single()
                .id
        syncer.syncEpisodes(seriesId)
        answer("get_series_info", TestResources.text("xtream/series_info_more.json"))
        return seriesId
    }

    @Test
    fun `episodes loaded again keep the new ones for the badge, until each is launched`() =
        runTest {
            val (data, playlistId) = setUp(series = 1)
            val seriesId = data.loadedSeries(playlistId)

            data.favorites.setFavorite(playlistId, ContentType.SERIES, seriesId, true)
            data.syncer.syncEpisodes(seriesId)

            val news =
                data.newEpisodes
                    .newEpisodes(playlistId)
                    .first()
                    .getValue(seriesId)
            assertThat(news.episodes).containsExactly(EpisodeKey(2, 2), EpisodeKey(3, 1))
            assertThat(news.badge).isEqualTo(NewEpisodesBadge.NewSeasonAndEpisodes(season = 3, otherEpisodes = 1))
            val listed =
                data.newEpisodes
                    .seriesWithNewEpisodes(playlistId)
                    .first()
                    .single()
            assertThat(listed.series.id).isEqualTo(seriesId)
            assertThat(listed.newEpisodes).isEqualTo(news)
            data.favorites.setFavorite(playlistId, ContentType.SERIES, seriesId, false)
            assertThat(data.newEpisodes.seriesWithNewEpisodes(playlistId).first()).isEmpty()

            data.newEpisodes.launched(seriesId, EpisodeKey(2, 2))
            data.newEpisodes.launched(seriesId, EpisodeKey(3, 1))
            assertThat(data.newEpisodes.newEpisodes(playlistId).first()).isEmpty()
        }

    @Test
    fun `after an update the followed series are checked, unless the badges are off`() =
        runTest {
            val (data, playlistId) = setUp(series = 1)
            val seriesId = data.loadedSeries(playlistId)
            data.favorites.setFavorite(playlistId, ContentType.SERIES, seriesId, true)

            data.preferences.update { it.copy(notifyNewEpisodes = false) }
            data.syncer.checkFollowedSeries(playlistId)
            assertThat(data.database.episodeDao().numbersOfSeries(seriesId)).hasSize(3)

            data.preferences.update { it.copy(notifyNewEpisodes = true) }
            data.syncer.checkFollowedSeries(playlistId)
            assertThat(
                data.newEpisodes
                    .newEpisodes(playlistId)
                    .first()
                    .keys,
            ).containsExactly(seriesId)
        }

    @Test
    fun `badges older than 14 days are gone`() =
        runTest {
            val (data, playlistId) = setUp(series = 1)
            val seriesId = data.loadedSeries(playlistId)
            data.syncer.syncEpisodes(seriesId)

            data.now += NewEpisodes.EXPIRY_MS

            assertThat(data.newEpisodes.newEpisodes(playlistId).first()).isEmpty()
            assertThat(data.newEpisodes.seriesWithNewEpisodes(playlistId).first()).isEmpty()
        }

    @Test
    fun `stream links are rebuilt from the encrypted credentials`() =
        runTest {
            val (data, playlistId) = setUp(live = 1)
            data.syncer.sync(playlistId)
            val channel =
                data.catalog
                    .channels(playlistId, "0")
                    .first()
                    .single()

            val url = data.playback.streamUrl(playlistId, ContentType.LIVE, channel.stream)

            assertThat(url).isEqualTo("${data.serverUrl}live/demo/secret/0.ts")
        }
}
