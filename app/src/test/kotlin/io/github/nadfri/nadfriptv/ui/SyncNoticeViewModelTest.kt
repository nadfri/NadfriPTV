package io.github.nadfri.nadfriptv.ui

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncNews
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncNotice
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeBrowseRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** SPEC-UX § 7: how an automatic update ended is said for a few seconds, then goes away. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncNoticeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val browse = FakeBrowseRepository().apply { signIn() }
    private val status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    private val sync =
        object : CatalogSyncController {
            override fun syncNow(playlist: Playlist, only: ContentType?) = Unit

            override fun status(playlistId: Long) = status
        }

    @Test
    fun `the end of an automatic update shows for a few seconds`() =
        runTest(main.dispatcher) {
            val viewModel = SyncNoticeViewModel(browse, sync)
            runCurrent()
            status.value = SyncStatus.Running(SyncProgress())
            runCurrent()
            status.value = SyncStatus.Succeeded(SyncProgress(), SyncNews(movies = 2), automatic = true)
            runCurrent()

            assertThat(viewModel.notice.value).isEqualTo(SyncNotice.Updated(SyncNews(movies = 2)))
            advanceTimeBy(SyncNoticeViewModel.SHOWN_MS + 1)
            assertThat(viewModel.notice.value).isNull()
        }
}
