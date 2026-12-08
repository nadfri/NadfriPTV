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

class HiddenWhenCutTest {
    @Test
    fun `a row inside the safe area is drawn`() {
        assertThat(isCut(top = 100f, bottom = 900f, height = 1080f, inset = 54f)).isFalse()
    }

    @Test
    fun `a row past the bottom safe area is hidden`() {
        assertThat(isCut(top = 700f, bottom = 1100f, height = 1080f, inset = 54f)).isTrue()
    }

    @Test
    fun `a row scrolled under the top safe area is hidden`() {
        assertThat(isCut(top = 20f, bottom = 400f, height = 1080f, inset = 54f)).isTrue()
    }
}
