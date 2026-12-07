package io.github.nadfri.nadfriptv.core.designsystem.focus

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WholeItemScrollTest {
    @Test
    fun `an item already whole does not scroll`() {
        assertThat(wholeItemScroll(start = 0, end = 400, visibleEnd = 900)).isEqualTo(0)
    }

    @Test
    fun `an item cut at the bottom scrolls until its end shows`() {
        assertThat(wholeItemScroll(start = 500, end = 1000, visibleEnd = 900)).isEqualTo(100)
    }

    @Test
    fun `an item cut at the top scrolls back to its start`() {
        assertThat(wholeItemScroll(start = -120, end = 300, visibleEnd = 900)).isEqualTo(-120)
    }

    @Test
    fun `an item taller than the screen shows its start`() {
        assertThat(wholeItemScroll(start = 200, end = 1300, visibleEnd = 900)).isEqualTo(200)
    }
}
