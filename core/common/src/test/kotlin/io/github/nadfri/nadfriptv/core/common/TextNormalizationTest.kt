package io.github.nadfri.nadfriptv.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TextNormalizationTest {
    @Test
    fun `ignores accents, case, punctuation and extra spaces`() {
        assertThat("  Télé-Matin  ".normalizedForMatching()).isEqualTo("tele matin")
        assertThat("ÉLÈVE  à  l'École".normalizedForMatching()).isEqualTo("eleve a l ecole")
    }

    @Test
    fun `keeps digits and non-Latin letters`() {
        assertThat("M6 Boutique".normalizedForMatching()).isEqualTo("m6 boutique")
        assertThat("الجزيرة HD".normalizedForMatching()).isEqualTo("الجزيرة hd")
    }

    @Test
    fun `the a to z key puts accented and lower case titles with their letter`() {
        val titles = listOf("Zénith", "Étoile", "avant", "L'Île")

        assertThat(titles.sortedBy { it.sortName() }).containsExactly("avant", "Étoile", "L'Île", "Zénith").inOrder()
    }
}
