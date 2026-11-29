package io.github.nadfri.nadfriptv.core.network.m3u

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ExtInfParserTest {
    @Test
    fun `reads quoted attributes and the title`() {
        val info = ExtInfParser.parse("""#EXTINF:-1 tvg-id="a.fr" tvg-logo="http://img.test/a.png",Chaîne A""")

        assertThat(info.title).isEqualTo("Chaîne A")
        assertThat(info.attributes).containsExactly("tvg-id", "a.fr", "tvg-logo", "http://img.test/a.png")
    }

    @Test
    fun `keeps commas inside quotes and in the title`() {
        val info = ExtInfParser.parse("""#EXTINF:-1 group-title="Info, Actu",Journal, édition du soir""")

        assertThat(info.attributes["group-title"]).isEqualTo("Info, Actu")
        assertThat(info.title).isEqualTo("Journal, édition du soir")
    }

    @Test
    fun `accepts single quotes, unquoted values and upper-case names`() {
        val info = ExtInfParser.parse("""#EXTINF:0 TVG-ID=b.fr group-title='Sport' tvg-chno=7,B""")

        assertThat(info.attributes).containsExactly("tvg-id", "b.fr", "group-title", "Sport", "tvg-chno", "7")
    }

    @Test
    fun `uses tvg-name when the title is missing or empty`() {
        assertThat(ExtInfParser.parse("""#EXTINF:-1 tvg-name="Nom seul"""").title).isEqualTo("Nom seul")
        assertThat(ExtInfParser.parse("""#EXTINF:-1 tvg-name="Nom seul",""").title).isEqualTo("Nom seul")
    }

    @Test
    fun `survives an unclosed quote and a bare duration`() {
        assertThat(ExtInfParser.parse("""#EXTINF:-1 tvg-id="cassé""").attributes["tvg-id"]).isEqualTo("cassé")
        assertThat(ExtInfParser.parse("#EXTINF:123.5,Titre").title).isEqualTo("Titre")
        assertThat(ExtInfParser.parse("#EXTINF:").title).isEmpty()
    }
}
