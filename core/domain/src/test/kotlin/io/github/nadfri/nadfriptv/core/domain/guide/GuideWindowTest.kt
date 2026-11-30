package io.github.nadfri.nadfriptv.core.domain.guide

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import org.junit.Test

/** SPEC-UX screen 05: the guide grid moves in half hours. */
class GuideWindowTest {
    private val halfHour = GuideWindow.STEP_MS

    @Test
    fun `the window starts on the half hour before now`() {
        val now = 10 * halfHour + 600_000

        val window = GuideWindow.around(now)

        assertThat(window.start).isEqualTo(9 * halfHour)
        assertThat(window.span).isEqualTo(5 * halfHour)
        assertThat(window.ticks).hasSize(5)
        assertThat(window.nowLine(now)).isWithin(0.001f).of((halfHour + 600_000f) / (5 * halfHour))
        assertThat(window.shifted(2).start).isEqualTo(11 * halfHour)
    }

    @Test
    fun `programmes are clipped to the window`() {
        val window = GuideWindow(0, 4 * halfHour)

        val clipped = window.placement(EpgProgram("ch1", -halfHour, halfHour, "Avant", null))

        assertThat(clipped).isEqualTo(GuideWindow.Placement(0f, 0.25f))
        assertThat(window.placement(EpgProgram("ch1", 4 * halfHour, 5 * halfHour, "Après", null))).isNull()
        assertThat(window.nowLine(5 * halfHour)).isNull()
    }
}
