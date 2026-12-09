package io.github.nadfri.nadfriptv.core.domain.search

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CategoryLanguageTest {
    private fun language(name: String) = CategoryLanguage.of(name)

    @Test
    fun `reads the code at the start of the name, whatever its symbol`() {
        assertThat(language("FR ✪ Films 4K")).isEqualTo("fr")
        assertThat(language("AR ❖ Séries")).isEqualTo("ar")
        assertThat(language("DE ✪ Kino")).isEqualTo("de")
        assertThat(language("|UK| Sport")).isEqualTo("en")
        assertThat(language("FR: Cinéma")).isEqualTo("fr")
        assertThat(language("[DE] Dokus")).isEqualTo("de")
        assertThat(language("EN - Movies")).isEqualTo("en")
    }

    @Test
    fun `ties a region to its language when it is certain`() {
        assertThat(language("REU ✪ Réunion")).isEqualTo("fr")
        assertThat(language("CAR ✪ Caraïbes")).isEqualTo("fr")
        assertThat(language("MA ❖ Maroc")).isEqualTo("ar")
        assertThat(language("UA | Новини")).isEqualTo("uk")
    }

    @Test
    fun `keeps an unknown two-letter code as it is`() {
        assertThat(language("AS ✪ Asia")).isEqualTo("AS")
    }

    @Test
    fun `a tag that is no language, or a name without code, has none`() {
        assertThat(language("VIP ❖ Films")).isNull()
        assertThat(language("4K ✪ Films")).isNull()
        assertThat(language("Films d'action")).isNull()
        assertThat(language("ARTE: Docs")).isNull()
        assertThat(language("TF1 HD")).isNull()
        assertThat(language("")).isNull()
    }

    @Test
    fun `without a code, reads the script of the name`() {
        assertThat(language("أفلام عربية")).isEqualTo("ar")
        assertThat(language("Фильмы")).isEqualTo("ru")
        assertThat(language("Ταινίες")).isEqualTo("el")
        assertThat(language("4K أفلام")).isEqualTo("ar")
    }
}
