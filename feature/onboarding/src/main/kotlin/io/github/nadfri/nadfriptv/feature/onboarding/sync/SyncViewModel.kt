package io.github.nadfri.nadfriptv.feature.onboarding.sync

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistRepository
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One row of the Synchronisation screen (SPEC-UX screen 02). */
@Immutable
data class SyncRow(val type: ContentType, val progress: TypeProgress)

@Immutable
data class SyncUiState(
    val playlistName: String = "",
    val rows: List<SyncRow> = ContentType.entries.map { SyncRow(it, TypeProgress.Waiting) },
    /** Waiting for the network before starting. */
    val waitingForNetwork: Boolean = false,
    /** Live TV is ready: « Commencer à regarder » is available while movies and series go on. */
    val canStartWatching: Boolean = false,
    val finished: Boolean = false,
    val error: SyncError? = null,
)

/** Shows the first sync of a playlist, which runs in WorkManager and outlives this screen. */
@HiltViewModel(assistedFactory = SyncViewModel.Factory::class)
class SyncViewModel
    @AssistedInject
    constructor(
        @Assisted private val playlistId: Long,
        private val playlists: PlaylistRepository,
        private val sync: CatalogSyncController,
    ) : ViewModel() {
        private val playlist = viewModelScope.async { playlists.get(playlistId) }

        val uiState: StateFlow<SyncUiState> =
            combine(flow { emit(playlist.await()) }, sync.status(playlistId)) { found, status ->
                uiStateOf(found?.name.orEmpty(), status)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SyncUiState())

        init {
            // Normally the Connexion screen already started it; after a process restart, start it again.
            viewModelScope.launch {
                val found = playlist.await() ?: return@launch
                if (sync.status(playlistId).first() == SyncStatus.Idle) sync.syncNow(found)
            }
        }

        fun onRetry() {
            viewModelScope.launch { playlist.await()?.let(sync::syncNow) }
        }

        @AssistedFactory
        interface Factory {
            fun create(playlistId: Long): SyncViewModel
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

internal fun uiStateOf(name: String, status: SyncStatus): SyncUiState {
    val progress =
        when (status) {
            is SyncStatus.Running -> status.progress
            is SyncStatus.Succeeded -> status.progress
            is SyncStatus.Failed -> status.progress
            SyncStatus.Idle, SyncStatus.Queued -> SyncProgress()
        }
    return SyncUiState(
        playlistName = name,
        rows = ContentType.entries.map { SyncRow(it, progress[it]) },
        waitingForNetwork = status == SyncStatus.Queued,
        canStartWatching = status is SyncStatus.Succeeded || progress.live is TypeProgress.Done,
        finished = status is SyncStatus.Succeeded,
        error = (status as? SyncStatus.Failed)?.error,
    )
}
