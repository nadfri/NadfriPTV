package io.github.nadfri.nadfriptv.core.data.work

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** SPEC-UX § 7: the end of an automatic update is announced over any screen. */
class SyncNoticeTest {
    private val running = SyncStatus.Running(SyncProgress())
    private val news = SyncNews(movies = 12, series = 3)

    private suspend fun notices(vararg statuses: SyncStatus) = flowOf(*statuses).automaticEndings().toList()

    @Test
    fun `an automatic update seen running is announced when it ends`() =
        runTest {
            assertThat(notices(SyncStatus.Idle, running, SyncStatus.Succeeded(SyncProgress(), news, automatic = true)))
                .containsExactly(SyncNotice.Updated(news))
            assertThat(
                notices(
                    SyncStatus.Queued,
                    SyncStatus.Failed(SyncError.SERVER_UNREACHABLE, SyncProgress(), automatic = true),
                ),
            ).containsExactly(SyncNotice.Failed(SyncError.SERVER_UNREACHABLE))
        }

    @Test
    fun `an update the user started, or one already over when watching starts, is not announced`() =
        runTest {
            assertThat(notices(running, SyncStatus.Succeeded(SyncProgress(), news, automatic = false))).isEmpty()
            assertThat(notices(SyncStatus.Succeeded(SyncProgress(), news, automatic = true))).isEmpty()
            assertThat(notices(SyncStatus.Failed(SyncError.SERVER_ERROR, SyncProgress(), automatic = true))).isEmpty()
        }
}
