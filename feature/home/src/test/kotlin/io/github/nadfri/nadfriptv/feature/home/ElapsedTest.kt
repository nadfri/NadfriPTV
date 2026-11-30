package io.github.nadfri.nadfriptv.feature.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ElapsedTest {
    private val minute = 60_000L

    @Test
    fun `uses the largest whole unit`() {
        assertThat(Elapsed.between(then = 0, now = 59_000)).isEqualTo(Elapsed.JustNow)
        assertThat(Elapsed.between(then = 0, now = 25 * minute)).isEqualTo(Elapsed.Minutes(25))
        assertThat(Elapsed.between(then = 0, now = 200 * minute)).isEqualTo(Elapsed.Hours(3))
        assertThat(Elapsed.between(then = 0, now = 50 * 60 * minute)).isEqualTo(Elapsed.Days(2))
    }

    @Test
    fun `a date in the future counts as just now`() {
        assertThat(Elapsed.between(then = 10 * minute, now = 0)).isEqualTo(Elapsed.JustNow)
    }
}
