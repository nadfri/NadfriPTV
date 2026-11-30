package io.github.nadfri.nadfriptv.core.network.xmltv

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.testing.TestResources
import io.github.nadfri.nadfriptv.core.testing.testDispatchers
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import okio.GzipSink
import okio.buffer
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class XmltvGuideTest {
    private val server = MockWebServer()
    private lateinit var connection: PlaylistConnection.Xtream

    @Before
    fun setUp() {
        server.start()
        connection = PlaylistConnection.Xtream(server.url("/").toString(), "demo", "secret")
    }

    @After
    fun tearDown() = server.close()

    private fun answer(body: Buffer) = server.enqueue(MockResponse.Builder().body(body).build())

    private fun guideXml() = Buffer().writeUtf8(TestResources.text("xmltv/guide.xml"))

    @Test
    fun `programmes of known channels are read with their first title and description`() =
        runTest {
            answer(guideXml())
            val client = XtreamClient({ OkHttpClient() }, testDispatchers(testScheduler))

            val programs = client.guide(connection) { channel, _, _ -> channel == "ch1.fr" }.toList().flatten()

            assertThat(programs.map { it.title }).containsExactly("Le Journal & la météo", "Série du soir").inOrder()
            assertThat(programs.first().description).isEqualTo("Toute l'actualité.")
            assertThat(programs.first().startAt).isEqualTo(1_796_058_000_000L)
            assertThat(programs.first().endAt).isEqualTo(1_796_061_600_000L)
            assertThat(server.takeRequest().url.encodedPath).isEqualTo("/xmltv.php")
        }

    @Test
    fun `a gzipped guide sent without content encoding is unzipped`() =
        runTest {
            val zipped = Buffer()
            GzipSink(zipped).buffer().use { it.writeAll(guideXml()) }
            answer(zipped)
            val client = XtreamClient({ OkHttpClient() }, testDispatchers(testScheduler))

            val programs = client.guide(connection) { _, _, _ -> true }.toList().flatten()

            assertThat(programs.map { it.epgChannelId }).containsExactly("ch1.fr", "ch1.fr", "unknown.uk")
        }

    @Test
    fun `malformed xml is an invalid response`() =
        runTest {
            answer(Buffer().writeUtf8("<tv><programme start=\"20261130180000\" stop"))
            val client = XtreamClient({ OkHttpClient() }, testDispatchers(testScheduler))

            val failure = runCatching { client.guide(connection) { _, _, _ -> true }.toList() }.exceptionOrNull()

            assertThat(failure).isInstanceOf(CatalogException.InvalidResponse::class.java)
        }
}
