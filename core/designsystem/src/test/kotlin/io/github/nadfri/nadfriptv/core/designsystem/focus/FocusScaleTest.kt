package io.github.nadfri.nadfriptv.core.designsystem.focus

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FocusScaleTest {
    @Test
    fun focusedElementGrowsSlightly() {
        assertThat(focusScale(focused = true, reducedMotion = false)).isEqualTo(1.06f)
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
