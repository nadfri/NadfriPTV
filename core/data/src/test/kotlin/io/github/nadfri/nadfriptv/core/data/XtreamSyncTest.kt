package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncCounts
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
            assertThat(data.catalog.categories(playlistId, ContentType.LIVE).first()).hasSize(40)
            assertThat(
                data.catalog
                    .search(playlistId, "chaine 7", limit = 5)
                    .channels
                    .map { it.name },
            ).containsExactly("Chaîne 7 4K")
            assertThat(
                data.playlists.all
                    .first()
                    .single()
                    .lastSyncAt,
            ).isEqualTo(1_000L)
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
                data.catalog
                    .search(playlistId, "tele nouv", 5)
                    .channels
                    .map { it.name },
            ).containsExactly("Télé Nouvelle")
            assertThat(data.catalog.search(playlistId, "arrivee", 5).channels).hasSize(1)
            assertThat(data.catalog.search(playlistId, "chaine 2", 5).channels).isEmpty()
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
