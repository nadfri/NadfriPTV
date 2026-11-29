package io.github.nadfri.nadfriptv.core.data.work

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ProgressThrottleTest {
    @Test
    fun `counts are passed on at most every interval, stage changes always`() =
        runTest {
            var now = 0L
            val published = mutableListOf<SyncProgress>()
            val throttle = ProgressThrottle(minIntervalMs = 300, nowMs = { now }) { published += it }

            throttle.offer(SyncProgress(live = TypeProgress.Running(0)))
            now = 100
            throttle.offer(SyncProgress(live = TypeProgress.Running(500)))
            now = 150
            throttle.offer(SyncProgress(live = TypeProgress.Done(900, 3)))
            now = 200
            throttle.offer(SyncProgress(live = TypeProgress.Done(900, 3), movies = TypeProgress.Running(0)))
            now = 250
            throttle.offer(SyncProgress(live = TypeProgress.Done(900, 3), movies = TypeProgress.Running(500)))
            now = 500
            throttle.offer(SyncProgress(live = TypeProgress.Done(900, 3), movies = TypeProgress.Running(1000)))

            assertThat(published.map { it.live to it.movies })
                .containsExactly(
                    TypeProgress.Running(0) to TypeProgress.Waiting,
                    TypeProgress.Done(900, 3) to TypeProgress.Waiting,
                    TypeProgress.Done(900, 3) to TypeProgress.Running(0),
                    TypeProgress.Done(900, 3) to TypeProgress.Running(1000),
                ).inOrder()
        }
}
