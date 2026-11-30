package io.github.nadfri.nadfriptv.feature.player.ui

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.feature.player.TrackOption
import org.junit.Test

class PlayerLabelsTest {
    @Test
    fun `audio tracks show their language and channels`() {
        assertThat(audioValue(TrackOption("0", "fre", null, channelCount = 6))).isEqualTo("FR 5.1")
        assertThat(audioValue(TrackOption("0", "en", null, channelCount = 2))).isEqualTo("EN 2.0")
        assertThat(audioValue(TrackOption("0", null, null))).isNull()
    }

    @Test
    fun `languages are named in the interface language`() {
        assertThat(languageName("eng", "fr")).isEqualTo("Anglais")
        assertThat(languageName("de", "fr")).isEqualTo("Allemand")
        assertThat(languageName("xyz", "fr")).isNull()
    }

    @Test
    fun `speeds use the decimal comma`() {
        assertThat(speedText(1.25f, "fr")).isEqualTo("1,25")
        assertThat(speedText(2f, "fr")).isEqualTo("2")
    }
}
