package io.github.nadfri.nadfriptv.core.ui

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PosterVeilTest {
    private val stale = MutableStateFlow(false)

    private fun TestScope.veil(): () -> PosterVeil {
        var last = PosterVeil.None
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { stale.toPosterVeil().collect { last = it } }
        return { last }
    }

    @Test
    fun `the veil comes after a short wait, the dots later, and both go at once`() =
        runTest {
            val veil = veil()

            stale.value = true
            advanceTimeBy(VEIL_DELAY_MS - 1)
            assertThat(veil()).isEqualTo(PosterVeil.None)
            advanceTimeBy(2)
            assertThat(veil()).isEqualTo(PosterVeil.Veiled)
            advanceTimeBy(DOTS_DELAY_MS - VEIL_DELAY_MS)
            assertThat(veil()).isEqualTo(PosterVeil.Waiting)

            stale.value = false
            assertThat(veil()).isEqualTo(PosterVeil.None)
        }

    @Test
    fun `a short load never shows the veil`() =
        runTest {
            val veil = veil()

            stale.value = true
            advanceTimeBy(VEIL_DELAY_MS - 50)
            stale.value = false
            advanceTimeBy(DOTS_DELAY_MS)

            assertThat(veil()).isEqualTo(PosterVeil.None)
        }
}
