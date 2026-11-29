package io.github.nadfri.nadfriptv.core.domain.playback

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import org.junit.Test

/** SPEC-UX § 5 and plan step 4: resume. */
class ResumeRulesTest {
    private fun at(positionMs: Long, durationMs: Long = 100_000) =
        PlaybackPosition(ContentType.MOVIE, 1, positionMs, durationMs, updatedAt = 0)

    @Test
    fun `no resume under 30 seconds`() {
        assertThat(ResumeRules.resumeAt(at(29_999))).isNull()
        assertThat(ResumeRules.resumeAt(at(30_000))).isEqualTo(30_000)
    }

    @Test
    fun `watched at 95 percent, then no resume`() {
        assertThat(ResumeRules.isWatched(at(94_999))).isFalse()
        assertThat(ResumeRules.isWatched(at(95_000))).isTrue()
        assertThat(ResumeRules.resumeAt(at(96_000))).isNull()
    }

    @Test
    fun `an unknown duration never counts as watched`() {
        assertThat(ResumeRules.isWatched(at(500_000, durationMs = 0))).isFalse()
        assertThat(ResumeRules.progress(at(500_000, durationMs = 0))).isNull()
    }

    @Test
    fun `progress bar only for a content to resume`() {
        assertThat(ResumeRules.progress(at(50_000))).isEqualTo(0.5f)
        assertThat(ResumeRules.progress(at(10_000))).isNull()
        assertThat(ResumeRules.progress(null)).isNull()
    }

    @Test
    fun `spec 5 - player timings`() {
        assertThat(PlayerTimings.CONTROLS_HIDE_MS).isEqualTo(5_000)
        assertThat(PlayerTimings.RESUME_AUTOSTART_MS).isEqualTo(6_000)
        assertThat(PlayerTimings.NEXT_EPISODE_COUNTDOWN_MS).isEqualTo(10_000)
        assertThat(PlayerTimings.SEEK_STEP_MS).isEqualTo(30_000)
    }
}
