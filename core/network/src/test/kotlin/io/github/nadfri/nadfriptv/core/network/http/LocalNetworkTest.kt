package io.github.nadfri.nadfriptv.core.network.http

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.network.CatalogException
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import java.net.InetAddress

class LocalNetworkTest {
    private val server = MockWebServer()

    @After
    fun tearDown() = server.close()

    private fun address(literal: String) = InetAddress.getByName(literal)

    @Test
    fun `private, link-local and unique local addresses are the local network, loopback and public ones are not`() {
        val local =
            listOf("10.0.2.2", "172.16.0.1", "172.31.255.1", "192.168.1.20", "169.254.3.4", "fe80::1", "fd12::1")
        val notLocal = listOf("127.0.0.1", "::1", "8.8.8.8", "172.32.0.1", "2001:db8::1")

        assertThat(local.filterNot { address(it).isLocalNetwork() }).isEmpty()
        assertThat(notLocal.filter { address(it).isLocalNetwork() }).isEmpty()
    }

    @Test
    fun `a server on the local network fails at once while access is refused`() {
        val client = clientWith(allowed = false)

        assertThrows(CatalogException.LocalNetworkBlocked::class.java) {
            client.newCall(Request.Builder().url("http://192.168.1.20:8080/player_api.php").build()).execute()
        }
    }

    @Test
    fun `a name resolved to the local network is refused too`() {
        val nas = Dns { listOf(InetAddress.getByName("192.168.1.20")) }
        val client = OkHttpClient.Builder().addInterceptor(LocalNetworkInterceptor({ false }, nas)).build()

        assertThrows(CatalogException.LocalNetworkBlocked::class.java) {
            client.newCall(Request.Builder().url("http://nas.home:8080/").build()).execute()
        }
    }

    @Test
    fun `other servers pass while access is refused, and nothing is looked up once it is allowed`() {
        server.start()
        server.enqueue(MockResponse(body = "ok"))
        server.enqueue(MockResponse(body = "ok"))
        val url = server.url("/")

        clientWith(allowed = false).newCall(Request.Builder().url(url).build()).execute().use {
            assertThat(it.body.string()).isEqualTo("ok")
        }
        val noLookup = Dns { error("looked up $it") }
        OkHttpClient
            .Builder()
            .addInterceptor(LocalNetworkInterceptor({ true }, noLookup))
            .build()
            .newCall(Request.Builder().url(url).build())
            .execute()
            .use { assertThat(it.code).isEqualTo(200) }
    }

    private fun clientWith(allowed: Boolean) =
        OkHttpClient.Builder().addInterceptor(LocalNetworkInterceptor({ allowed })).build()
}
