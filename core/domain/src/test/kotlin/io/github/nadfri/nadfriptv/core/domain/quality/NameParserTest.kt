package io.github.nadfri.nadfriptv.core.domain.quality

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Quality
import org.junit.Test

/** SPEC-UX § 8: quality markers are removed from category and channel names. */
class NameParserTest {
    private fun display(name: String) = NameParser.parse(name).displayName

    private fun quality(name: String) = NameParser.parse(name).quality

    @Test
    fun `spec 8 - removes every quality marker, in any form`() {
        listOf("TF1 HD", "TF1 FHD", "TF1 (4K)", "TF1 [UHD]", "TF1 SD", "TF1 720p", "TF1 1080p", "TF1 ᴴᴰ", "TF1 HD+")
            .forEach { assertThat(display(it)).isEqualTo("TF1") }
    }

    @Test
    fun `spec 8 - reads the announced quality, the highest when several`() {
        assertThat(quality("Arte SD")).isEqualTo(Quality.SD)
        assertThat(quality("Arte 1080p")).isEqualTo(Quality.FHD)
        assertThat(quality("Arte 4K HEVC")).isEqualTo(Quality.UHD)
        assertThat(quality("Arte")).isNull()
    }

    @Test
    fun `spec 8 - removes codec markers like HEVC and H265`() {
        assertThat(display("Canal+ HEVC")).isEqualTo("Canal+")
        assertThat(display("Canal+ H.265 FHD")).isEqualTo("Canal+")
    }

    @Test
    fun `keeps HEVC apart from the resolution, instead of dropping it`() {
        listOf("TF1 HEVC", "TF1 H.265", "TF1 [H265]", "Film x265 FHD").forEach {
            assertThat(NameParser.parse(it).hevc).isTrue()
        }
        assertThat(NameParser.parse("TF1 HEVC").quality).isNull()
        assertThat(NameParser.parse("Film x265 FHD").quality).isEqualTo(Quality.FHD)
        assertThat(NameParser.parse("TF1 H264 HD").hevc).isFalse()
        assertThat(NameParser.parse("HEVCTV").hevc).isFalse()
    }

    @Test
    fun `removes language prefixes and keeps the language apart`() {
        listOf("FR: TF1", "FR | TF1", "|FR| TF1", "[FR] TF1", "TF1 (FR)").forEach {
            val parsed = NameParser.parse(it)
            assertThat(parsed.displayName).isEqualTo("TF1")
            assertThat(parsed.language).isEqualTo("fr")
        }
    }

    @Test
    fun `a quality in brackets is a quality, even stuck to a word`() {
        assertThat(NameParser.parse("FR ✪ FILMS[HD]").displayName).isEqualTo("FR ✪ FILMS")
        assertThat(NameParser.parse("Canal [HD]").quality).isEqualTo(Quality.HD)
        assertThat(NameParser.parse("Canal [HD]").language).isNull()
    }

    @Test
    fun `a version tag like VF or VO stays, so two categories never share a name`() {
        val vf = NameParser.parse("FR ◉ ANIME [VF]")
        assertThat(vf.displayName).isEqualTo("FR ◉ ANIME [VF]")
        assertThat(vf.language).isNull()
        assertThat(display("FR ✪ FILMS [VO]")).isEqualTo("FR ✪ FILMS [VO]")
        assertThat(display("FR ✪ FILMS [VOSTFR]")).isEqualTo("FR ✪ FILMS [VOSTFR]")
        assertThat(display("FR ✪ FILMS[4K]")).isEqualTo("FR ✪ FILMS")
    }

    @Test
    fun `does not touch words that merely contain a marker`() {
        assertThat(display("HDTV Classics")).isEqualTo("HDTV Classics")
        assertThat(display("RMC: Sport")).isEqualTo("RMC: Sport")
        assertThat(display("M6 Boutique")).isEqualTo("M6 Boutique")
    }

    @Test
    fun `a name made only of markers keeps its original text`() {
        assertThat(display("HD")).isEqualTo("HD")
    }
}
