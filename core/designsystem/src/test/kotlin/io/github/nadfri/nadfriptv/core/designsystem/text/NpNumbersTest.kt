package io.github.nadfri.nadfriptv.core.designsystem.text

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NpNumbersTest {
    @Test
    fun numbersFollowTheInterfaceLanguage() {
        val french = integerFormatFor("fr").format(6_500).replace(' ', ' ').replace(' ', ' ')

        assertThat(french).isEqualTo("6 500")
        assertThat(integerFormatFor("en").format(6_500)).isEqualTo("6,500")
    }
}
