package io.github.nadfri.nadfriptv.feature.onboarding.sync

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import org.junit.Test

/** SPEC-UX screen 02 and plan step 5: every sync state has its screen state. */
class SyncUiStateTest {
    private val liveDone = SyncProgress(live = TypeProgress.Done(1248, 42), movies = TypeProgress.Running(4310))

    @Test
    fun `waiting for the network`() {
        val state = uiStateOf("Salon", SyncStatus.Queued)

        assertThat(state.waitingForNetwork).isTrue()
        assertThat(
            state.rows.map {
                it.progress
            },
        ).containsExactly(TypeProgress.Waiting, TypeProgress.Waiting, TypeProgress.Waiting)
        assertThat(state.canStartWatching).isFalse()
    }

    @Test
    fun `spec 02 - live TV is watchable as soon as channels are in, movies keep loading`() {
        val running = uiStateOf("Salon", SyncStatus.Running(SyncProgress(live = TypeProgress.Running(500))))
        val liveReady = uiStateOf("Salon", SyncStatus.Running(liveDone))

        assertThat(running.canStartWatching).isFalse()
        assertThat(liveReady.canStartWatching).isTrue()
        assertThat(liveReady.finished).isFalse()
        assertThat(liveReady.rows[1].progress).isEqualTo(TypeProgress.Running(4310))
        assertThat(liveReady.playlistName).isEqualTo("Salon")
    }

    @Test
    fun `finished, and failed with its reason`() {
        assertThat(uiStateOf("Salon", SyncStatus.Succeeded(liveDone)).finished).isTrue()

        val failed = uiStateOf("Salon", SyncStatus.Failed(SyncError.SERVER_UNREACHABLE, liveDone))
        assertThat(failed.error).isEqualTo(SyncError.SERVER_UNREACHABLE)
        assertThat(failed.canStartWatching).isTrue()
        assertThat(uiStateOf("Salon", SyncStatus.Idle).error).isNull()
    }
}
