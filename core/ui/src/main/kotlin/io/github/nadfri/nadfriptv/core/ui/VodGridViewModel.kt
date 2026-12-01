package io.github.nadfri.nadfriptv.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.cachedIn
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.domain.browse.VodSelection
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.VodSort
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Films or Séries grid (SPEC-UX screen 06): merged categories on the left, the titles of the selected
 * one in the remembered sort. [uiState] describes the screen; [posters] pages the titles, read from the
 * database only as the grid scrolls.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class VodGridViewModel(
    private val type: ContentType,
    browse: BrowseRepository,
    private val vod: VodRepository,
    favorites: FavoritesRepository,
    dispatchers: AppDispatchers,
) : ViewModel() {
    private val selectedKey = MutableStateFlow<String?>(null)

    private val selection: Flow<Selection?> =
        browse.session
            .flatMapLatest { session ->
                if (session == null) return@flatMapLatest flowOf(null)
                val id = session.playlist.id
                VodSelection
                    .of(vod.categories(id, type), vod.categorySettings(id, type), selectedKey)
                    .map { Selection(id, session.sortOf(type), it) }
            }.distinctUntilChanged()
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 1)

    /** The kept titles, for a heart on their poster. */
    private val favoriteIds: Flow<Set<Long>> =
        browse.session.flatMapLatest { session ->
            if (session == null) flowOf(emptySet()) else favorites.favoriteIds(session.playlist.id, type)
        }

    /** Seasons of the opened series, for their posters; films have none. */
    private val seasonCounts: Flow<Map<Long, Int>> =
        browse.session.flatMapLatest { session ->
            if (session == null ||
                type != ContentType.SERIES
            ) {
                flowOf(emptyMap())
            } else {
                vod.seasonCounts(session.playlist.id)
            }
        }

    /** How far each started film was watched, by film id; series show none on their posters. */
    private val progress: Flow<Map<Long, Float>> =
        if (type != ContentType.MOVIE) {
            flowOf(emptyMap())
        } else {
            vod.positions(type).map { positions ->
                positions
                    .mapNotNull { position ->
                        ResumeRules.progress(position)?.let { position.contentId to it }
                    }.toMap()
            }
        }

    val uiState: StateFlow<VodGridUiState> =
        selection
            .flatMapLatest { selection ->
                val selected = selection?.vod?.selected
                if (selection == null || selected == null) {
                    return@flatMapLatest flowOf(selection.toUiState(count = 0))
                }
                vod.count(selection.playlistId, type, selected.remoteIds).map { selection.toUiState(it) }
            }.combine(favoriteIds) { state, ids -> state.copy(favoriteIds = ids) }
            .combine(seasonCounts) { state, seasons -> state.copy(seasonCounts = seasons) }
            .combine(progress) { state, progress -> state.copy(progress = progress) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VodGridUiState())

    val posters: Flow<PagingData<PosterItem>> =
        selection
            .map { it?.query() }
            .distinctUntilChanged()
            .flatMapLatest { query -> if (query == null) flowOf(NoPosters) else pages(query) }
            // Paging reads and maps in the scope it is cached in: on the main thread, the database read and
            // the parsing of every title into a poster took about 0.1 s of a new category on the Wanbo.
            .cachedIn(CoroutineScope(viewModelScope.coroutineContext + dispatchers.default))

    /** The titles of one category in one sort, as posters. */
    protected abstract fun pages(query: Query): Flow<PagingData<PosterItem>>

    fun onSelectCategory(key: String) {
        selectedKey.value = key
    }

    fun onSelectSort(sort: VodSort) {
        viewModelScope.launch { vod.saveSort(type, sort) }
    }

    /** What [pages] reads. */
    data class Query(val playlistId: Long, val categoryRemoteIds: List<String>, val sort: VodSort)

    private data class Selection(val playlistId: Long, val sort: VodSort, val vod: VodSelection) {
        /** Null while no category is selected: nothing to page then. */
        fun query() = vod.selected?.let { Query(playlistId, it.remoteIds, sort) }
    }

    private fun Selection?.toUiState(count: Int) =
        VodGridUiState(
            categories =
                this
                    ?.vod
                    ?.categories
                    .orEmpty()
                    .map { GridCategory(it.key, it.name) },
            selectedCategory = this?.vod?.selected?.key,
            selectedName = this?.vod?.selected?.name,
            count = count,
            sort = this?.sort ?: VodSort.NEWEST,
            loading = false,
        )

    private fun BrowseSession.sortOf(type: ContentType) =
        if (type == ContentType.SERIES) preferences.seriesSort else preferences.movieSort

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L

        private val Complete = LoadState.NotLoading(endOfPaginationReached = true)
        val CompleteLoadStates = LoadStates(Complete, Complete, Complete)

        /** An empty list that says it is complete, so the grid shows « nothing here » rather than loading. */
        val NoPosters = PagingData.from(emptyList<PosterItem>(), sourceLoadStates = CompleteLoadStates)
    }
}
