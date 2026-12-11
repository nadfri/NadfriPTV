package io.github.nadfri.nadfriptv.feature.onboarding.sync

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistRepository
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val salon = Playlist(id = 4, name = "Salon", kind = PlaylistKind.XTREAM, lastSyncAt = null)

    private class FakePlaylists(private val playlist: Playlist?) : PlaylistRepository {
        override val all: Flow<List<Playlist>> = flowOf(listOfNotNull(playlist))

        override suspend fun get(id: Long) = playlist?.takeIf { it.id == id }

        override suspend fun add(name: String, connection: PlaylistConnection) = error("not used")

        override suspend fun delete(id: Long) = error("not used")
    }

    private class FakeSync(initial: SyncStatus) : CatalogSyncController {
        val status = MutableStateFlow(initial)
        val started = mutableListOf<Long>()

        override fun syncNow(playlist: Playlist, only: ContentType?) {
            started += playlist.id
        }

        override fun status(playlistId: Long): Flow<SyncStatus> = status
    }

    @Test
    fun `follows the background sync until live TV is ready`() =
        runTest {
            val sync = FakeSync(SyncStatus.Queued)
            val viewModel = SyncViewModel(salon.id, FakePlaylists(salon), sync)

            viewModel.uiState.test {
                assertThat(awaitItem().playlistName).isEmpty()
                val queued = awaitItem()
                assertThat(queued.playlistName).isEqualTo("Salon")
                assertThat(queued.waitingForNetwork).isTrue()

                sync.status.value = SyncStatus.Running(SyncProgress(live = TypeProgress.Running(500)))
                assertThat(awaitItem().canStartWatching).isFalse()

                sync.status.value = SyncStatus.Running(SyncProgress(live = TypeProgress.Done(900, 12)))
                assertThat(awaitItem().canStartWatching).isTrue()
            }
            assertThat(sync.started).isEmpty()
        }

    @Test
    fun `starts the sync when none exists, and retries after a failure`() =
        runTest {
            val sync = FakeSync(SyncStatus.Idle)
            val viewModel = SyncViewModel(salon.id, FakePlaylists(salon), sync)
            advanceUntilIdle()
            assertThat(sync.started).containsExactly(4L)

            sync.status.value = SyncStatus.Failed(SyncError.SERVER_UNREACHABLE, SyncProgress())
            viewModel.uiState.test {
                var state = awaitItem()
                while (state.error == null) state = awaitItem()
                assertThat(state.error).isEqualTo(SyncError.SERVER_UNREACHABLE)
            }
            viewModel.onRetry()
            advanceUntilIdle()

            assertThat(sync.started).containsExactly(4L, 4L)
        }
}
