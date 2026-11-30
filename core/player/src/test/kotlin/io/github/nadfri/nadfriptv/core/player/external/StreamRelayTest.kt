package io.github.nadfri.nadfriptv.core.player.external

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Before
import org.junit.Test

/** A real loopback relay in front of a fake provider. */
class StreamRelayTest {
    private val provider = MockWebServer()
    private val providerClient =
        OkHttpClient
            .Builder()
            .addInterceptor {
                it.proceed(
                    it
                        .request()
                        .newBuilder()
                        .header("User-Agent", "NadfriPTV")
                        .build(),
                )
            }.build()
    private var now = 0L
    private val keepAlive =
        object : RelayKeepAlive {
            var running = false

            override fun start() {
                running = true
            }

            override fun stop() {
                running = false
            }
        }
    private val relay =
        LocalStreamRelay(
            { providerClient },
            AppDispatchers(Dispatchers.IO, Dispatchers.Default),
            { now },
            keepAlive,
        )
    private val player = OkHttpClient.Builder().retryOnConnectionFailure(false).build()

    @Before
    fun setUp() = provider.start()

    @After
    fun tearDown() {
        relay.close()
        provider.close()
    }

    private fun get(url: String, range: String? = null) =
        player
            .newCall(
                Request
                    .Builder()
                    .url(url)
                    .header("User-Agent", "VLC/3.0.21 LibVLC/3.0.21")
                    .apply { range?.let { header("Range", it) } }
                    .build(),
            ).execute()

    @Test
    fun `the provider sees NadfriPTV and the player gets the bytes with their range`() {
        provider.enqueue(
            MockResponse
                .Builder()
                .code(206)
                .addHeader("Content-Type", "video/mp4")
                .addHeader("Content-Range", "bytes 10-14/100")
                .addHeader("Set-Cookie", "session=1")
                .body("hello")
                .build(),
        )
        val local = runBlocking { relay.open(provider.url("/movie/user/pass/42.mp4").toString()) }

        get(local, range = "bytes=10-14").use { response ->
            assertThat(response.code).isEqualTo(206)
            assertThat(response.header("Content-Range")).isEqualTo("bytes 10-14/100")
            assertThat(response.header("Set-Cookie")).isNull()
            assertThat(response.body.string()).isEqualTo("hello")
        }
        val sent = provider.takeRequest()
        assertThat(sent.url.encodedPath).isEqualTo("/movie/user/pass/42.mp4")
        assertThat(sent.headers["User-Agent"]).isEqualTo("NadfriPTV")
        assertThat(sent.headers["Range"]).isEqualTo("bytes=10-14")
    }

    @Test
    fun `a provider that serves ranges is said to, even when it writes the header wrong`() {
        // Seen with a real provider: « Accept-Ranges: 0-211992184 ». VLC then cannot seek, and
        // starts from the beginning instead of the resume position.
        provider.enqueue(
            MockResponse
                .Builder()
                .code(206)
                .addHeader("Content-Range", "bytes 0-4/100")
                .addHeader("Accept-Ranges", "0-100")
                .body("hello")
                .build(),
        )
        val local = runBlocking { relay.open(provider.url("/movie/user/pass/42.mp4").toString()) }

        get(local, range = "bytes=0-").use { assertThat(it.header("Accept-Ranges")).isEqualTo("bytes") }
    }

    @Test
    fun `the local address hides the credentials but keeps the file name`() {
        val local = runBlocking { relay.open(provider.url("/movie/user/pass/42.mkv").toString()) }

        assertThat(local).startsWith("http://127.0.0.1:")
        assertThat(local).endsWith("/42.mkv")
        assertThat(local).doesNotContain("user")
        assertThat(local).doesNotContain("pass")
    }

    @Test
    fun `the app is kept alive while relaying, until no player has read for a while`() {
        val local = runBlocking { relay.open(provider.url("/movie/user/pass/42.mp4").toString()) }
        provider.enqueue(MockResponse.Builder().body("x").build())
        assertThat(keepAlive.running).isTrue()

        now += LocalStreamRelay.IDLE_MS - 1
        get(local).use { it.body.string() }
        while (relay.reading > 0) Thread.sleep(5)
        now += LocalStreamRelay.IDLE_MS - 1
        relay.closeIfIdle()
        assertThat(keepAlive.running).isTrue()

        now += 1
        relay.closeIfIdle()
        assertThat(keepAlive.running).isFalse()
        assertThat(runCatching { get(local).close() }.isFailure).isTrue()
    }

    @Test
    fun `a closed relay serves nothing more`() {
        val local = runBlocking { relay.open(provider.url("/live/user/pass/7.ts").toString()) }
        relay.close()

        assertThat(runCatching { get(local).close() }.isFailure).isTrue()
    }
}
