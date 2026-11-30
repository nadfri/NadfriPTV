package io.github.nadfri.nadfriptv.core.designsystem.focus

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NpScrollOnlyIfHiddenTest {
    private val spec = NpScrollOnlyIfHidden(margin = 10f)

    private fun distance(
        offset: Float,
        size: Float,
    ) = spec.calculateScrollDistance(offset, size, containerSize = 540f)

    @Test
    fun `an element already on screen does not move the page`() {
        assertThat(distance(offset = 280f, size = 40f)).isEqualTo(0f)
    }

    @Test
    fun `an element below the screen scrolls just enough to show it and its margin`() {
        assertThat(distance(offset = 520f, size = 100f)).isEqualTo(90f)
    }

    @Test
    fun `an element above the screen scrolls back to its top and its margin`() {
        assertThat(distance(offset = -30f, size = 40f)).isEqualTo(-40f)
    }

    @Test
    fun `an element touching the edge moves only by the margin`() {
        assertThat(distance(offset = 460f, size = 80f)).isEqualTo(10f)
    }

    @Test
    fun `an element taller than the screen shows its top`() {
        assertThat(distance(offset = 100f, size = 600f)).isEqualTo(90f)
    }
}
