package io.github.nadfri.nadfriptv.core.common

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClockTicksTest {
    @Test
    fun `ticks now, then on each period boundary`() =
        runTest {
            val start = 90_000L
            val clock = Clock { start + currentTime }

            val ticks = clock.ticks(periodMs = 60_000).take(3).toList()

            assertThat(ticks).containsExactly(90_000L, 120_000L, 180_000L).inOrder()
        }
}
