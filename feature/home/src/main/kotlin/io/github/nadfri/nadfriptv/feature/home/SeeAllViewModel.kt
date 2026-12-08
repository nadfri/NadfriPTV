package io.github.nadfri.nadfriptv.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.domain.browse.HomeRows
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.ui.PosterItem
import io.github.nadfri.nadfriptv.core.ui.SeeAllUiState
import io.github.nadfri.nadfriptv.core.ui.posterMarks
import io.github.nadfri.nadfriptv.core.ui.toPoster
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * « Voir tout » of a Home row, whatever the category of its titles: the [HomeRows.NEWEST_LIMIT] newest
 * films or series, as « Nouveautés » in Films and Séries, or every rated one, best first. It opens on the
 * row's kind of title; the tabs switch.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = SeeAllViewModel.Factory::class)
class SeeAllViewModel
    @AssistedInject
    constructor(
        @Assisted private val ranking: TitleRanking,
        @Assisted initialType: ContentType,
        private val browse: BrowseRepository,
        private val vod: VodRepository,
        private val favorites: FavoritesRepository,
        dispatchers: AppDispatchers,
        newEpisodes: NewEpisodesRepository,
        newTitles: NewTitlesRepository,
    ) : ViewModel() {
        private val type = MutableStateFlow(initialType)

        val uiState: StateFlow<SeeAllUiState> =
            type
                .flatMapLatest { type ->
                    posterMarks(type, browse, vod, favorites, newTitles, newEpisodes)
                        .map { SeeAllUiState(type, it, loading = false) }
                }.flowOn(dispatchers.default)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SeeAllUiState())

        val posters: Flow<PagingData<PosterItem>> =
            combine(browse.session.map { it?.playlist?.id }.distinctUntilChanged(), type, ::Pair)
                .flatMapLatest { (playlistId, type) ->
                    if (playlistId ==
                        null
                    ) {
                        flowOf(NoPosters)
                    } else {
                        pages(playlistId, type)
                    }
                }
                // As in the grids: paging reads and maps off the main thread.
                .cachedIn(CoroutineScope(viewModelScope.coroutineContext + dispatchers.default))

        fun onSelectType(type: ContentType) {
            this.type.value = type
        }

        private fun pages(
            playlistId: Long,
            type: ContentType,
        ): Flow<PagingData<PosterItem>> =
            if (ranking == TitleRanking.NEWEST) {
                newest(playlistId, type).map { PagingData.from(it, sourceLoadStates = AllLoaded) }
            } else if (type == ContentType.SERIES) {
                vod.allSeries(playlistId, ranking).map { page -> page.map { it.toPoster() } }
            } else {
                vod.allMovies(playlistId, ranking).map { page -> page.map { it.toPoster() } }
            }

        /** A short list, read at once rather than paged. */
        private fun newest(
            playlistId: Long,
            type: ContentType,
        ): Flow<List<PosterItem>> =
            if (type == ContentType.SERIES) {
                browse.newestSeries(playlistId, HomeRows.NEWEST_LIMIT).map { list -> list.map { it.toPoster() } }
            } else {
                browse.newestMovies(playlistId, HomeRows.NEWEST_LIMIT).map { list -> list.map { it.toPoster() } }
            }

        @AssistedFactory
        interface Factory {
            fun create(ranking: TitleRanking, initialType: ContentType): SeeAllViewModel
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            private val Complete = LoadState.NotLoading(endOfPaginationReached = true)

            val AllLoaded = LoadStates(Complete, Complete, Complete)

            /** Nothing to page without a playlist, and saying so: the page shows « nothing here ». */
            val NoPosters = PagingData.from(emptyList<PosterItem>(), sourceLoadStates = AllLoaded)
        }
    }
