package io.github.nadfri.nadfriptv.core.data.work

import androidx.work.Data
import androidx.work.WorkInfo
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.MissingConnectionException
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.sync.UnreadableFileException
import io.github.nadfri.nadfriptv.core.network.CatalogException
import org.junit.Test
import java.io.IOException
import java.util.UUID

class SyncWorkDataTest {
    private val progress = SyncProgress(TypeProgress.Done(1248, 42), TypeProgress.Running(4310), TypeProgress.Waiting)

    private fun info(
        state: WorkInfo.State,
        output: Data = Data.EMPTY,
        running: Data = Data.EMPTY,
        tags: Set<String> = emptySet(),
    ) = WorkInfo(UUID.randomUUID(), state, tags, output, running)

    @Test
    fun `what an update brought, and who started it, reach the screens`() {
        val automatic = setOf(SyncWorkData.TAG_AUTOMATIC)
        val update = SyncWorkData.progress(progress, news = SyncNews(movies = 12, series = 3))
        val firstLoad = SyncWorkData.progress(progress)

        assertThat(SyncWorkData.status(info(WorkInfo.State.SUCCEEDED, output = update, tags = automatic)))
            .isEqualTo(SyncStatus.Succeeded(progress, SyncNews(12, 3), automatic = true))
        assertThat(SyncWorkData.status(info(WorkInfo.State.SUCCEEDED, output = firstLoad)))
            .isEqualTo(SyncStatus.Succeeded(progress, news = null, automatic = false))
        val failed = SyncWorkData.progress(progress, SyncError.SERVER_UNREACHABLE)
        assertThat(SyncWorkData.status(info(WorkInfo.State.FAILED, output = failed, tags = automatic)))
            .isEqualTo(SyncStatus.Failed(SyncError.SERVER_UNREACHABLE, progress, automatic = true))
    }

    @Test
    fun `progress survives the trip through WorkManager`() {
        assertThat(SyncWorkData.readProgress(SyncWorkData.progress(progress))).isEqualTo(progress)
    }

    @Test
    fun `work states become screen states`() {
        val data = SyncWorkData.progress(progress)
        val failed = SyncWorkData.progress(progress, SyncError.ACCOUNT_EXPIRED)

        assertThat(SyncWorkData.status(null)).isEqualTo(SyncStatus.Idle)
        assertThat(SyncWorkData.status(info(WorkInfo.State.CANCELLED))).isEqualTo(SyncStatus.Idle)
        assertThat(SyncWorkData.status(info(WorkInfo.State.ENQUEUED))).isEqualTo(SyncStatus.Queued)
        assertThat(
            SyncWorkData.status(info(WorkInfo.State.RUNNING, running = data)),
        ).isEqualTo(SyncStatus.Running(progress))
        assertThat(
            SyncWorkData.status(info(WorkInfo.State.SUCCEEDED, output = data)),
        ).isEqualTo(SyncStatus.Succeeded(progress))
        assertThat(SyncWorkData.status(info(WorkInfo.State.FAILED, output = failed)))
            .isEqualTo(SyncStatus.Failed(SyncError.ACCOUNT_EXPIRED, progress))
        assertThat(
            SyncWorkData.status(info(WorkInfo.State.FAILED)),
        ).isEqualTo(SyncStatus.Failed(SyncError.SERVER_ERROR, SyncProgress()))
    }

    @Test
    fun `plan step 5 - every failure gets an explanation`() {
        val cases =
            mapOf(
                CatalogException.InvalidCredentials() to SyncError.INVALID_CREDENTIALS,
                CatalogException.AccountExpired(null) to SyncError.ACCOUNT_EXPIRED,
                CatalogException.ServerUnreachable(IOException()) to SyncError.SERVER_UNREACHABLE,
                CatalogException.InvalidResponse() to SyncError.NOT_A_PLAYLIST,
                CatalogException.InvalidAddress() to SyncError.INVALID_ADDRESS,
                CatalogException.LocalNetworkBlocked() to SyncError.LOCAL_NETWORK_DENIED,
                CatalogException.HttpError(401) to SyncError.INVALID_CREDENTIALS,
                CatalogException.HttpError(404) to SyncError.INVALID_ADDRESS,
                CatalogException.HttpError(503) to SyncError.SERVER_ERROR,
                UnreadableFileException(IOException()) to SyncError.FILE_UNREADABLE,
                MissingConnectionException() to SyncError.MISSING_CONNECTION,
            )

        cases.forEach { (error, expected) -> assertThat(SyncError.of(error)).isEqualTo(expected) }
        assertThat(SyncError.entries.filter { it.isTransient })
            .containsExactly(SyncError.SERVER_UNREACHABLE, SyncError.SERVER_ERROR)
    }
}
