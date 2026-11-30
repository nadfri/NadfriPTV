package io.github.nadfri.nadfriptv.feature.player.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class InitialsTest {
    @Test
    fun `a player's badge takes its initials`() {
        assertThat(initials("VLC")).isEqualTo("VLC")
        assertThat(initials("MX Player")).isEqualTo("MP")
        assertThat(initials("just-player")).isEqualTo("JP")
        assertThat(initials(" ")).isEqualTo("?")
    }
}
