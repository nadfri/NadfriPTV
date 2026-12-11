package io.github.nadfri.nadfriptv.core.network.xtream

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.testing.CatalogGenerator
import io.github.nadfri.nadfriptv.core.testing.TestResources
import io.github.nadfri.nadfriptv.core.testing.testDispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Test

class XtreamClientTest {
    private val server = MockWebServer()
    private lateinit var connection: PlaylistConnection.Xtream

    @Before
    fun setUp() {
        server.start()
        connection = PlaylistConnection.Xtream(server.url("/").toString(), "demo", "secret")
    }

    @After
    fun tearDown() = server.close()

    private fun TestScope.client(http: () -> OkHttpClient = ::OkHttpClient) =
        XtreamClient(
            http,
            testDispatchers(testScheduler),
        )

    @Test
    fun `the http client is built on the first request, not when the client is created`() =
        runTest {
            var built = 0
            val client = client { OkHttpClient().also { built++ } }
            assertThat(built).isEqualTo(0)
            answerFile("xtream/auth_ok.json")

            client.authenticate(connection)

            assertThat(built).isEqualTo(1)
        }

    private fun answer(body: String, code: Int = 200) =
        server.enqueue(
            MockResponse
                .Builder()
                .code(code)
                .body(body)
                .build(),
        )

    private fun answerFile(path: String) = answer(TestResources.text(path))

    private suspend fun <T> expectFailure(block: suspend () -> T): Throwable =
        runCatching { block() }.exceptionOrNull() ?: error("Expected a failure")

    @Test
    fun `authenticates and reads the subscription`() =
        runTest {
            answerFile("xtream/auth_ok.json")

            val info = client().authenticate(connection)

            assertThat(info.status).isEqualTo("Active")
            assertThat(info.expiresAt).isEqualTo(1_924_988_400_000L)
            assertThat(info.maxConnections).isEqualTo(2)
            val request = server.takeRequest()
            assertThat(request.url.encodedPath).isEqualTo("/player_api.php")
            assertThat(request.url.queryParameter("password")).isEqualTo("secret")
        }

    @Test
    fun `reports refused, expired and forbidden accounts`() =
        runTest {
            answerFile("xtream/auth_refused.json")
            answerFile("xtream/auth_expired.json")
            answer("Forbidden", code = 403)

            assertThat(expectFailure { client().authenticate(connection) })
                .isInstanceOf(CatalogException.InvalidCredentials::class.java)
            val expired = expectFailure { client().authenticate(connection) }
            assertThat((expired as CatalogException.AccountExpired).expiresAt).isEqualTo(1_600_000_000_000L)
            assertThat(expectFailure { client().authenticate(connection) })
                .isInstanceOf(CatalogException.InvalidCredentials::class.java)
        }

    @Test
    fun `an HTML page or a server error is reported, never parsed`() =
        runTest {
            answer("<html>Maintenance</html>")
            answer("", code = 500)

            assertThat(expectFailure { client().authenticate(connection) })
                .isInstanceOf(CatalogException.InvalidResponse::class.java)
            assertThat((expectFailure { client().authenticate(connection) } as CatalogException.HttpError).code)
                .isEqualTo(500)
        }

    @Test
    fun `an unreachable server is reported as such`() =
        runTest {
            server.close()

            assertThat(expectFailure { client().authenticate(connection) })
                .isInstanceOf(CatalogException.ServerUnreachable::class.java)
        }

    @Test
    fun `reads channels whatever the type of each field`() =
        runTest {
            answerFile("xtream/live_streams.json")

            val channels = client().liveStreams(connection).toList().flatten()

            assertThat(channels.map { it.remoteId }).containsExactly("1001", "1002", "1004").inOrder()
            assertThat(channels[0].number).isEqualTo(1)
            assertThat(channels[0].epgChannelId).isEqualTo("info24.fr")
            assertThat(channels[1].number).isEqualTo(2)
            assertThat(channels[1].logoUrl).isNull()
            assertThat(channels[2].number).isNull()
            assertThat(channels[2].logoUrl).isNull()
            assertThat(server.takeRequest().url.queryParameter("action")).isEqualTo("get_live_streams")
        }

    @Test
    fun `emits big lists in batches of 500`() =
        runTest {
            answer(CatalogGenerator.xtreamLiveStreams(count = 1_200))

            val batches = client().liveStreams(connection).toList()

            assertThat(batches.map { it.size }).containsExactly(500, 500, 200).inOrder()
        }

    @Test
    fun `an empty catalogue sent as an object or null gives nothing`() =
        runTest {
            answer("{}")
            answer("null")

            assertThat(client().movies(connection).toList()).isEmpty()
            assertThat(client().series(connection).toList()).isEmpty()
        }

    @Test
    fun `a truncated list fails as an invalid response`() =
        runTest {
            answer("""[{"stream_id":1,"name":"A"},{"stream_id":2,"na""")

            assertThat(expectFailure { client().liveStreams(connection).toList() })
                .isInstanceOf(CatalogException.InvalidResponse::class.java)
        }

    @Test
    fun `reads movies, series and categories`() =
        runTest {
            answerFile("xtream/vod_streams.json")
            answerFile("xtream/series.json")
            answerFile("xtream/live_categories.json")

            val movies = client().movies(connection).toList().flatten()
            val series = client().series(connection).toList().flatten()
            val categories = client().categories(connection, ContentType.LIVE)

            assertThat(movies.map { it.rating }).containsExactly(7.4f, null, 6.5f).inOrder()
            assertThat(movies[0].year).isEqualTo(2021)
            assertThat(movies[0].addedAt).isEqualTo(1_700_000_100_000L)
            assertThat(movies[1].addedAt).isNull()
            assertThat(series[0].year).isEqualTo(2019)
            assertThat(series[1].rating).isNull()
            assertThat(series[1].lastModifiedAt).isNull()
            assertThat(categories.map { it.remoteId to it.name }).containsExactly(
                "1" to "FR | Info",
                "2" to "FR | Sport",
            )
        }

    @Test
    fun `reads a movie sheet, or nothing when the panel sends an empty list`() =
        runTest {
            answerFile("xtream/vod_info.json")
            answerFile("xtream/vod_info_empty.json")

            val details = client().movieDetails(connection, "2001")
            val empty = client().movieDetails(connection, "2002")

            assertThat(details?.durationSeconds).isEqualTo(5_400)
            assertThat(details?.backdropUrl).isEqualTo("http://img.example.test/backdrop.jpg")
            assertThat(details?.trailerYoutubeId).isEqualTo("abcDEF123")
            assertThat(empty).isNull()
            assertThat(server.takeRequest().url.queryParameter("vod_id")).isEqualTo("2001")
        }

    @Test
    fun `reads the sheet and the episodes grouped by season in both panel formats`() =
        runTest {
            answerFile("xtream/series_info.json")
            answerFile("xtream/series_info_array.json")

            val info = client().seriesInfo(connection, "3001")
            val episodes = info.episodes
            val fromArrays = client().seriesInfo(connection, "3002")

            assertThat(episodes.map { it.season to it.number }).containsExactly(1 to 1, 1 to 2, 2 to 1).inOrder()
            assertThat(episodes[0].durationSeconds).isEqualTo(2_700)
            assertThat(episodes[0].plot).isEqualTo("Debut.")
            assertThat(episodes[0].imageUrl).isEqualTo("http://img.example.test/e1.jpg")
            assertThat(episodes[1].imageUrl).isNull()
            assertThat(episodes[1].durationSeconds).isNull()
            assertThat(fromArrays.episodes.map { it.remoteId to it.season })
                .containsExactly("50001" to 1, "50002" to 2)
            assertThat(info.details?.plot).isEqualTo("Un phare sur une ile.")
            assertThat(info.details?.backdropUrl).isEqualTo("http://img.example.test/b.jpg")
            assertThat(info.details?.trailerYoutubeId).isEqualTo("phAreTr41l3")
            assertThat(fromArrays.details).isNull()
        }

    @Test
    fun `decodes the Base64 titles of the short guide`() =
        runTest {
            answerFile("xtream/short_epg.json")

            val programs = client().shortEpg(connection, streamId = "1001", limit = 4)

            assertThat(programs).hasSize(1)
            assertThat(programs[0].title).isEqualTo("Journal de 20 h")
            assertThat(programs[0].description).isEqualTo("Les informations du soir.")
            assertThat(programs[0].startAt).isEqualTo(1_735_758_000_000L)
            assertThat(programs[0].epgChannelId).isEqualTo("info24.fr")
        }
}
