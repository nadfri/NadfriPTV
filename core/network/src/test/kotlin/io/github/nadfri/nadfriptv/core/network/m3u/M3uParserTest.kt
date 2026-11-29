package io.github.nadfri.nadfriptv.core.network.m3u

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.testing.CatalogGenerator
import io.github.nadfri.nadfriptv.core.testing.TestResources
import okio.Buffer
import org.junit.Assert.assertThrows
import org.junit.Test

class M3uParserTest {
    private fun parse(text: String) = M3uParser.parse(Buffer().writeUtf8(text)).toList()

    @Test
    fun `reads a real-looking playlist with BOM, CRLF, EXTGRP, options and bare links`() {
        val entries = parse(TestResources.text("m3u/small.m3u"))

        assertThat(entries.map { it.title })
            .containsExactly(
                "Info 24 HD",
                "Sport 1",
                "Radio sans attributs",
                "1004.m3u8",
                "Nom seul",
                "La Serie S01 E02",
                "La Serie - S01E03",
            ).inOrder()
        assertThat(entries[0].group).isEqualTo("FR | Info, Actu")
        assertThat(entries[0].tvgId).isEqualTo("news.fr")
        assertThat(entries[1].tvgChannelNumber).isEqualTo(7)
        assertThat(entries[1].url).isEqualTo("http://stream.example.test/live/user/pass/1002.ts")
        assertThat(entries[2].group).isEqualTo("Radios")
        assertThat(entries[3].group).isNull()
    }

    @Test
    fun `accepts old Mac line ends`() {
        val entries = parse("#EXTM3U\r#EXTINF:-1,A\rhttp://s.example.test/a\r#EXTINF:-1,B\rhttp://s.example.test/b")

        assertThat(entries.map { it.title }).containsExactly("A", "B").inOrder()
    }

    @Test
    fun `an empty playlist with a header has no entries`() {
        assertThat(parse("#EXTM3U\n")).isEmpty()
    }

    @Test
    fun `an HTML error page is not a playlist`() {
        assertThrows(CatalogException.InvalidResponse::class.java) {
            parse("<html><body>Forbidden</body></html>")
        }
    }

    @Test
    fun `reads lazily, one entry at a time`() {
        val source = Buffer().writeUtf8(CatalogGenerator.m3u(count = 10_000))
        val sizeBefore = source.size

        val first = M3uParser.parse(source).first()

        assertThat(first.title).isEqualTo("Chaîne 0 SD")
        assertThat(source.size).isGreaterThan(sizeBefore - 1_000)
    }
}
