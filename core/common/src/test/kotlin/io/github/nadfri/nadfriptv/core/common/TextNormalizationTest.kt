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
}
