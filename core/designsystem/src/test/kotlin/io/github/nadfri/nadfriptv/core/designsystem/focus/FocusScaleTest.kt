package io.github.nadfri.nadfriptv.core.designsystem.focus

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FocusScaleTest {
    @Test
    fun focusedElementGrowsSlightly() {
        assertThat(focusScale(focused = true, reducedMotion = false)).isEqualTo(1.06f)
    }

    @Test
    fun postersGrowLessThanButtons() {
        assertThat(focusScale(focused = true, reducedMotion = false, scale = 1.05f)).isEqualTo(1.05f)
        assertThat(focusScale(focused = true, reducedMotion = true, scale = 1.05f)).isEqualTo(1f)
    }

    @Test
    fun reducedAnimationsDisableTheScale() {
        assertThat(focusScale(focused = true, reducedMotion = true)).isEqualTo(1f)
    }

    @Test
    fun unfocusedElementKeepsItsSize() {
        assertThat(focusScale(focused = false, reducedMotion = false)).isEqualTo(1f)
    }
}
