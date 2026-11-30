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

    @Test
    fun ratingsKeepOneDecimalInTheInterfaceLanguage() {
        assertThat(ratingFormatFor("fr").format(7.4f.toDouble())).isEqualTo("7,4")
        assertThat(ratingFormatFor("fr").format(8.0)).isEqualTo("8,0")
        assertThat(ratingFormatFor("en").format(7.44)).isEqualTo("7.4")
    }

    @Test
    fun clockTimesUseTwentyFourHoursInFrench() {
        val format = clockFormatFor("fr").apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }

        assertThat(format.format(java.util.Date(20 * 3_600_000L + 45 * 60_000L))).isEqualTo("20:45")
    }
}
