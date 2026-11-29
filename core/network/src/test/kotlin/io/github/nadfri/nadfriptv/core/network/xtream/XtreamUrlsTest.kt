package io.github.nadfri.nadfriptv.core.network.xtream

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import org.junit.Assert.assertThrows
import org.junit.Test

class XtreamUrlsTest {
    @Test
    fun `normalises what the user types into the server root`() {
        val expected = "http://tv.example.test:8080/"

        assertThat(XtreamUrls.serverRoot("tv.example.test:8080").toString()).isEqualTo(expected)
        assertThat(XtreamUrls.serverRoot(" http://tv.example.test:8080/ ").toString()).isEqualTo(expected)
        assertThat(
            XtreamUrls.serverRoot("http://tv.example.test:8080/player_api.php?username=a&password=b").toString(),
        ).isEqualTo(expected)
        assertThat(XtreamUrls.serverRoot("https://tv.example.test/panel/").toString())
            .isEqualTo("https://tv.example.test/panel")
    }

    @Test
    fun `rejects an address that is not a URL`() {
        assertThrows(CatalogException.InvalidAddress::class.java) { XtreamUrls.serverRoot("pas une adresse") }
    }

    @Test
    fun `encodes credentials with special characters`() {
        val connection = PlaylistConnection.Xtream("tv.example.test", "jean pierre", "p@ss/&=?")

        val api = XtreamUrls.api(connection, "get_live_streams")
        val stream = XtreamUrls.stream(connection, ContentType.LIVE, "12", null)

        assertThat(api.queryParameter("password")).isEqualTo("p@ss/&=?")
        assertThat(api.queryParameter("action")).isEqualTo("get_live_streams")
        assertThat(stream).isEqualTo("http://tv.example.test/live/jean%20pierre/p@ss%2F&=%3F/12.ts")
    }

    @Test
    fun `stream links use the folder and extension of each type`() {
        val connection = PlaylistConnection.Xtream("http://tv.example.test:80", "u", "p")

        assertThat(XtreamUrls.stream(connection, ContentType.MOVIE, "7", "mkv"))
            .isEqualTo("http://tv.example.test/movie/u/p/7.mkv")
        assertThat(XtreamUrls.stream(connection, ContentType.SERIES, "8", null))
            .isEqualTo("http://tv.example.test/series/u/p/8.mp4")
    }

    @Test
    fun `connection toString hides every secret`() {
        val text = PlaylistConnection.Xtream("tv.example.test", "user", "secret").toString()

        assertThat(text).doesNotContain("secret")
        assertThat(text).doesNotContain("user,")
        assertThat(text).doesNotContain("tv.example.test")
    }
}
