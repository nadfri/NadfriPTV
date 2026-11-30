package io.github.nadfri.nadfriptv.core.domain.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NextUpTest {
    @Test
    fun `the card waits for the last ten seconds`() {
        assertThat(NextUp.secondsLeft(positionMs = 2_689_000, durationMs = 2_700_000)).isNull()
        assertThat(NextUp.secondsLeft(positionMs = 2_690_000, durationMs = 2_700_000)).isEqualTo(10)
    }

    @Test
    fun `seconds are rounded up and stop at zero`() {
        assertThat(NextUp.secondsLeft(positionMs = 2_694_200, durationMs = 2_700_000)).isEqualTo(6)
        assertThat(NextUp.secondsLeft(positionMs = 2_700_500, durationMs = 2_700_000)).isEqualTo(0)
    }

    @Test
    fun `no card without a known duration`() {
        assertThat(NextUp.secondsLeft(positionMs = 0, durationMs = 0)).isNull()
    }
}
