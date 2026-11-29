package io.github.nadfri.nadfriptv.core.domain.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** SPEC-UX § 5: speed 0.5× to 2×, remembered per series and per movie. */
class PlaybackSpeedTest {
    @Test
    fun `spec 5 - speeds go from half to double`() {
        assertThat(PlaybackSpeed.choices.first()).isEqualTo(0.5f)
        assertThat(PlaybackSpeed.choices.last()).isEqualTo(2f)
    }

    @Test
    fun `a stored value snaps to the closest offered speed`() {
        assertThat(PlaybackSpeed.coerce(1.3f)).isEqualTo(1.25f)
        assertThat(PlaybackSpeed.coerce(9f)).isEqualTo(2f)
        assertThat(PlaybackSpeed.coerce(null)).isEqualTo(1f)
    }

    @Test
    fun `spec 5 - every episode of a series shares one speed, each movie has its own`() {
        assertThat(SpeedScope.OfSeries(7).storageKey).isEqualTo("series_7")
        assertThat(SpeedScope.OfMovie(7).storageKey).isEqualTo("movie_7")
    }
}
