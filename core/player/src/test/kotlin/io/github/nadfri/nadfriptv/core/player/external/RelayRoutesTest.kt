package io.github.nadfri.nadfriptv.core.player.external

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RelayRoutesTest {
    private val routes = RelayRoutes("http://provider.test/live/u/p/index.m3u8?token=1", "abc")

    @Test
    fun `the main path leads to the stream with its query`() {
        assertThat(routes.mainPath).isEqualTo("/abc/index.m3u8")
        assertThat(routes.target("/abc/index.m3u8")).isEqualTo("http://provider.test/live/u/p/index.m3u8?token=1")
    }

    @Test
    fun `files next to a playlist are fetched next to the stream`() {
        assertThat(routes.target("/abc/seg-1.ts")).isEqualTo("http://provider.test/live/u/p/seg-1.ts")
    }

    @Test
    fun `anything else is refused`() {
        assertThat(routes.target("/other/index.m3u8")).isNull()
        assertThat(routes.target("/abc/")).isNull()
        assertThat(routes.target("/abc/../../x")).isNull()
    }

    @Test
    fun `the Range header is found whatever its case`() {
        assertThat(RelayHeaders.range(listOf("Host: x", "range: bytes=0-"))).isEqualTo("bytes=0-")
        assertThat(RelayHeaders.range(listOf("Host: x"))).isNull()
    }
}
