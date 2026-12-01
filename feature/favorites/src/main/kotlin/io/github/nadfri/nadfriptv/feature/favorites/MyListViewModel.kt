package io.github.nadfri.nadfriptv.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Favoris (SPEC-UX screen 14): what the user keeps and what they played, for the active playlist. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MyListViewModel
    @Inject
    constructor(
        browse: BrowseRepository,
        private val favorites: FavoritesRepository,
        private val newEpisodes: NewEpisodesRepository,
    ) : ViewModel() {
        private val filter = MutableStateFlow(MyListFilter.ALL)

        val uiState: StateFlow<MyListUiState> =
            browse.session
                .flatMapLatest { session ->
                    if (session == null) return@flatMapLatest flowOf(MyListUiState(loading = false))
                    val id = session.playlist.id
                    combine(
                        favorites.favorites(id),
                        favorites.history(id),
                        filter,
                        newEpisodes.seriesWithNewEpisodes(id),
                        ::myListOf,
                    )
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MyListUiState())

        fun onSelectFilter(filter: MyListFilter) {
            this.filter.value = filter
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
