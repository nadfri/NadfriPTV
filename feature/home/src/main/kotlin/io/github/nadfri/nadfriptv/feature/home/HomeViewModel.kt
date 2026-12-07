package io.github.nadfri.nadfriptv.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Home (SPEC-UX screen 03): resume, new and top-rated rows of the active playlist, and « Mettre à jour ». */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        private val browse: BrowseRepository,
        private val sync: CatalogSyncController,
        private val newEpisodes: NewEpisodesRepository,
        private val newTitles: NewTitlesRepository,
        private val clock: Clock,
    ) : ViewModel() {
        val uiState: StateFlow<HomeUiState> =
            browse.session
                .flatMapLatest { session ->
                    if (session == null) return@flatMapLatest flowOf(HomeUiState(loading = false))
                    val playlist = session.playlist
                    combine(
                        browse.home(playlist.id, ROW_SIZE),
                        sync.status(playlist.id),
                        newEpisodes.seriesWithNewEpisodes(playlist.id),
                        newEpisodes.followedSeriesIds(playlist.id),
                        newTitles.all(playlist.id),
                    ) { content, status, news, followed, fresh ->
                        val now = clock.now()
                        val (resume, rows) =
                            content.toCards(news.associate { it.series.id to it.newEpisodes }, followed, fresh, now)
                        HomeUiState(
                            loading = false,
                            lastSyncAt = playlist.lastSyncAt,
                            now = now,
                            updating = status == SyncStatus.Queued || status is SyncStatus.Running,
                            waitingForNetwork = status == SyncStatus.Queued,
                            updateFailed = status is SyncStatus.Failed,
                            resume = resume,
                            newEpisodes = newEpisodesCards(news, resume),
                            titleRows = rows,
                        )
                    }
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState())

        /** « Mettre à jour »: syncs the catalogue now; a sync already running is left alone. */
        fun onUpdateNow() {
            viewModelScope.launch { browse.session.first()?.let { sync.syncNow(it.playlist) } }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
