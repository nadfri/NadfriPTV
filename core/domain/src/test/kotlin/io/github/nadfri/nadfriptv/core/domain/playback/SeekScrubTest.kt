package io.github.nadfri.nadfriptv.core.domain.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SeekScrubTest {
    @Test
    fun `a tap moves 10 s, a held key 30 s, then a minute`() {
        assertThat(SeekScrub.move(600_000, forward = true, repeatCount = 0, durationMs = 7_200_000))
            .isEqualTo(610_000)
        assertThat(SeekScrub.move(600_000, forward = false, repeatCount = 20, durationMs = 7_200_000))
            .isEqualTo(570_000)
        assertThat(SeekScrub.move(600_000, forward = true, repeatCount = 50, durationMs = 7_200_000))
            .isEqualTo(660_000)
    }

    @Test
    fun `the cursor stops at the start and at the end`() {
        assertThat(SeekScrub.move(4_000, forward = false, repeatCount = 0, durationMs = 7_200_000)).isEqualTo(0)
        assertThat(SeekScrub.move(7_195_000, forward = true, repeatCount = 0, durationMs = 7_200_000))
            .isEqualTo(7_200_000)
    }
}
