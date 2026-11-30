package io.github.nadfri.nadfriptv.core.designsystem.focus

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NpScrollOnlyIfHiddenTest {
    private fun distance(
        offset: Float,
        size: Float,
    ) = NpScrollOnlyIfHidden.calculateScrollDistance(offset, size, containerSize = 540f)

    @Test
    fun `an element already on screen does not move the page`() {
        assertThat(distance(offset = 280f, size = 40f)).isEqualTo(0f)
    }

    @Test
    fun `an element below the screen scrolls just enough to show it`() {
        assertThat(distance(offset = 520f, size = 100f)).isEqualTo(80f)
    }

    @Test
    fun `an element above the screen scrolls back to its top`() {
        assertThat(distance(offset = -30f, size = 40f)).isEqualTo(-30f)
    }
}
