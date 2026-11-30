package io.github.nadfri.nadfriptv.core.domain.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ExternalReturnTest {
    @Test
    fun `VLC and MX Player positions are kept as they are`() {
        val resume = ExternalReturn.resolve(ExternalResult.Reported(2_832_000, 7_443_000), 1_000, 99_000, null)
        assertThat(resume).isEqualTo(ExternalResume.Exact(2_832_000, 7_443_000))
    }

    @Test
    fun `a reported position without duration keeps the duration known before leaving`() {
        val resume = ExternalReturn.resolve(ExternalResult.Reported(60_000, null), 0, 60_000, 3_600_000)
        assertThat(resume).isEqualTo(ExternalResume.Exact(60_000, 3_600_000))
    }

    @Test
    fun `a zero position from the player falls back to the estimate`() {
        val resume = ExternalReturn.resolve(ExternalResult.Reported(0, 3_600_000), 10_000, 50_000, 3_600_000)
        assertThat(resume).isEqualTo(ExternalResume.Estimated(60_000))
    }

    @Test
    fun `another player gives start plus the time spent away`() {
        val resume = ExternalReturn.resolve(ExternalResult.Unreported, 2_832_000, 600_000, 7_443_000)
        assertThat(resume).isEqualTo(ExternalResume.Estimated(3_432_000))
    }

    @Test
    fun `an estimate past the end means watched`() {
        val resume = ExternalReturn.resolve(ExternalResult.Unreported, 7_000_000, 600_000, 7_443_000)
        assertThat(resume).isEqualTo(ExternalResume.Watched)
    }

    @Test
    fun `playing to the end is watched, a failure changes nothing`() {
        assertThat(ExternalReturn.resolve(ExternalResult.Completed, 0, 1, null)).isEqualTo(ExternalResume.Watched)
        assertThat(ExternalReturn.resolve(ExternalResult.Failed, 0, 1, null)).isEqualTo(ExternalResume.Unchanged)
    }
}
