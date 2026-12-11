package io.github.nadfri.nadfriptv.core.domain.title

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Quality
import org.junit.Test

class ProviderTitleTest {
    @Test
    fun `language, year and quality leave the title for facts and badges`() {
        assertThat(ProviderTitle.parse("FR ★ I, Robot - 2004 [4K]"))
            .isEqualTo(TitleParts("I, Robot", 2004, listOf("FR", "4K"), "FR", Quality.UHD))
        assertThat(ProviderTitle.parse("FR ★ Amsterdamned : Legacy - 2025 [HD]"))
            .isEqualTo(TitleParts("Amsterdamned : Legacy", 2025, listOf("FR", "HD"), "FR", Quality.HD))
    }

    @Test
    fun `the year from the catalogue wins and a title made of a year stays whole`() {
        assertThat(ProviderTitle.parse("EN ✪ Blade Runner 2049", knownYear = 2017))
            .isEqualTo(TitleParts("Blade Runner 2049", 2017, listOf("EN"), "EN"))
        assertThat(ProviderTitle.parse("1917").title).isEqualTo("1917")
        assertThat(ProviderTitle.parse("Le Dîner (2011)")).isEqualTo(TitleParts("Le Dîner", 2011, emptyList()))
    }

    @Test
    fun `a plain title is left alone`() {
        assertThat(ProviderTitle.parse("Sweet Tooth")).isEqualTo(TitleParts("Sweet Tooth", null, emptyList()))
    }

    @Test
    fun `a language in the name is read whatever its form`() {
        assertThat(ProviderTitle.parse("|EN| The Night Shift [FHD]").language).isEqualTo("EN")
        assertThat(ProviderTitle.parse("|EN| The Night Shift [FHD]").quality).isEqualTo(Quality.FHD)
    }

    @Test
    fun `a three letter tag of the provider is its language, a word that is no language is not`() {
        assertThat(ProviderTitle.parse("EAR ★ عنبر الموت").language).isEqualTo("EAR")
        assertThat(ProviderTitle.parse("TAR ★ Muhtemel Aşk").badges).containsExactly("TAR")
        val vip = ProviderTitle.parse("VIP ❖ Sweet Tooth")
        assertThat(vip.title).isEqualTo("Sweet Tooth")
        assertThat(vip.language).isNull()
    }

    @Test
    fun `a card keeps the title alone`() {
        assertThat(ProviderTitle.card("DE ★ Wir - 2019 [HD]")).isEqualTo("Wir")
        assertThat(ProviderTitle.card("Sweet Tooth")).isEqualTo("Sweet Tooth")
    }

    @Test
    fun `an episode keeps only its own title`() {
        assertThat(ProviderTitle.episode("FR ★ Sweet Tooth - S01E01 - Out of the Deep Woods [4K]"))
            .isEqualTo("Out of the Deep Woods")
        assertThat(ProviderTitle.episode("Épisode 3")).isEqualTo("Épisode 3")
    }
}
