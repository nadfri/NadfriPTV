package io.github.nadfri.nadfriptv.core.ui

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.ContentType
import org.junit.Test

class PageUpdateTest {
    private fun SyncStatus.forMovies() = toPageUpdate(ContentType.MOVIE, lastSyncAt = 5, now = 9)

    @Test
    fun `a finished or never started update shows when the films were last updated`() {
        assertThat(SyncStatus.Idle.forMovies()).isEqualTo(PageUpdate.Idle(5, 9))
        assertThat(SyncStatus.Succeeded(SyncProgress()).forMovies()).isEqualTo(PageUpdate.Idle(5, 9))
        assertThat(SyncStatus.Queued.forMovies()).isEqualTo(PageUpdate.Waiting)
    }

    @Test
    fun `while a whole update reads the channels, the films only say it runs`() {
        val channels = SyncProgress(live = TypeProgress.Running(300))
        assertThat(SyncStatus.Running(channels).forMovies()).isEqualTo(PageUpdate.Running(null))

        val films = channels.copy(movies = TypeProgress.Running(1_200))
        assertThat(SyncStatus.Running(films).forMovies()).isEqualTo(PageUpdate.Running(1_200))
    }

    @Test
    fun `a failed update of the series alone is not shown on Films`() {
        val failed = SyncStatus.Failed(SyncError.SERVER_UNREACHABLE, SyncProgress(), only = ContentType.SERIES)
        assertThat(failed.forMovies()).isEqualTo(PageUpdate.Idle(5, 9))

        val whole = SyncStatus.Failed(SyncError.SERVER_UNREACHABLE, SyncProgress())
        assertThat(whole.forMovies()).isEqualTo(PageUpdate.Failed(SyncError.SERVER_UNREACHABLE))
    }
}
