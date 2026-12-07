package io.github.nadfri.nadfriptv.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.domain.browse.MergedCategory
import io.github.nadfri.nadfriptv.core.domain.browse.VodSelection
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
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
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
    private val browse: BrowseRepository,
    private val vod: VodRepository,
    private val favorites: FavoritesRepository,
    dispatchers: AppDispatchers,
    private val clock: Clock,
    newEpisodes: NewEpisodesRepository? = null,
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
            .flatMapLatest { selected ->
                if (selected == null || selected.vod.selected != VodSelection.Newest) {
                    flowOf(selected)
                } else {
                    newestPosters(selected.playlistId).map { selected.copy(newest = it) }
                }
            }.flowOn(dispatchers.default)
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 1)

    private val marks = posterMarks(type, browse, vod, favorites, newEpisodes).flowOn(dispatchers.default)

    val uiState: StateFlow<VodGridUiState> =
        selection
            .flatMapLatest { selection ->
                count(selection).map { selection.toUiState(it) }
            }.combine(marks) { state, marks ->
                state.copy(
                    favoriteIds = marks.favoriteIds,
                    seasonCounts = marks.seasonCounts,
                    progress = marks.progress,
                    seriesBadges = marks.seriesBadges,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VodGridUiState())

    val posters: Flow<PagingData<PosterItem>> =
        selection
            .distinctUntilChangedBy {
                it?.let { selection ->
                    Triple(selection.query(), selection.favoritePlaylist, selection.newest)
                }
            }.flatMapLatest { selected ->
                val newest = selected?.newest
                val favoritePlaylist = selected?.favoritePlaylist
                val query = selected?.query()
                when {
                    newest != null -> flowOf(PagingData.from(newest, sourceLoadStates = CompleteLoadStates))
                    favoritePlaylist != null -> favoritePages(favoritePlaylist)
                    query != null -> pages(query)
                    else -> flowOf(NoPosters)
                }
            }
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

    private data class Selection(
        val playlistId: Long,
        val sort: VodSort,
        val vod: VodSelection,
        val newest: List<PosterItem>? = null,
    ) {
        val favoritePlaylist get() = playlistId.takeIf { vod.selected == MergedCategory.Favorites }

        fun query() =
            vod.selected
                ?.takeUnless { it == VodSelection.Newest || it == MergedCategory.Favorites }
                ?.let { Query(playlistId, it.remoteIds, sort) }
    }

    private fun count(selection: Selection?): Flow<Int> {
        val query = selection?.query()
        val favoritePlaylist = selection?.favoritePlaylist
        return when {
            selection?.newest != null -> flowOf(selection.newest.size)
            favoritePlaylist != null -> favorites.favoriteTitleCount(favoritePlaylist, type)
            query != null -> vod.count(query.playlistId, type, query.categoryRemoteIds)
            else -> flowOf(0)
        }
    }

    private fun newestPosters(playlistId: Long): Flow<List<PosterItem>> =
        when (type) {
            ContentType.MOVIE ->
                browse.newestMovies(playlistId, NEWEST_LIMIT).map { titles ->
                    val now = clock.now()
                    titles.map { it.toPoster(now) }
                }
            ContentType.SERIES ->
                browse.newestSeries(playlistId, NEWEST_LIMIT).map { titles ->
                    val now = clock.now()
                    titles.map { it.toPoster(now) }
                }
            ContentType.LIVE -> error("Live channels are not in the movie and series grids")
        }

    private fun favoritePages(playlistId: Long): Flow<PagingData<PosterItem>> =
        when (type) {
            ContentType.MOVIE ->
                favorites.favoriteMovies(playlistId).map { page ->
                    val now = clock.now()
                    page.map { it.toPoster(now) }
                }
            ContentType.SERIES -> favorites.favoriteSeries(playlistId).map { page -> page.map { it.toPoster() } }
            ContentType.LIVE -> error("Live channels are not in the movie and series grids")
        }

    private fun Selection?.toUiState(count: Int) =
        VodGridUiState(
            categories =
                this
                    ?.vod
                    ?.categories
                    .orEmpty()
                    .map { GridCategory(it.key, it.name) },
            catalogEmpty = this?.vod?.catalogEmpty ?: true,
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
        const val NEWEST_LIMIT = 40

        private val Complete = LoadState.NotLoading(endOfPaginationReached = true)
        val CompleteLoadStates = LoadStates(Complete, Complete, Complete)

        /** An empty list that says it is complete, so the grid shows « nothing here » rather than loading. */
        val NoPosters = PagingData.from(emptyList<PosterItem>(), sourceLoadStates = CompleteLoadStates)
    }
}
