package io.github.nadfri.nadfriptv.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.domain.browse.BrowseCategory
import io.github.nadfri.nadfriptv.core.domain.browse.HomeRows
import io.github.nadfri.nadfriptv.core.domain.browse.VodSelection
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.TitleKind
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
 * Films or Séries grid (SPEC-UX screen 06): provider categories on the left, the titles of the selected
 * one in the remembered sort. [uiState] describes the screen; [posters] pages the titles, read from the
 * database only as the grid scrolls.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class VodGridViewModel(
    private val kind: TitleKind,
    private val browse: BrowseRepository,
    private val vod: VodRepository,
    private val favorites: FavoritesRepository,
    dispatchers: AppDispatchers,
    newTitles: NewTitlesRepository,
    private val updater: PageUpdater,
    newEpisodes: NewEpisodesRepository? = null,
) : ViewModel() {
    private val type = kind.contentType
    private val selectedKey = MutableStateFlow<String?>(null)

    private val selection: Flow<Selection?> =
        browse.session
            .flatMapLatest { session ->
                if (session == null) return@flatMapLatest flowOf(null)
                val id = session.playlist.id
                VodSelection
                    .of(vod.categories(id, type), vod.categorySettings(id, type), selectedKey)
                    .map { Selection(id, session.sortOf(kind), it) }
            }.distinctUntilChanged()
            .flatMapLatest { selected ->
                val listed = selected?.let { listedPosters(it.playlistId, it.vod.selected) }
                if (selected == null || listed == null) {
                    flowOf(selected)
                } else {
                    listed.map { selected.copy(listed = it) }
                }
            }.flowOn(dispatchers.default)
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 1)

    private val marks = posterMarks(type, browse, vod, favorites, newTitles, newEpisodes).flowOn(dispatchers.default)

    val uiState: StateFlow<VodGridUiState> =
        selection
            .flatMapLatest { selection ->
                count(selection).map { selection.toUiState(it) }
            }.combine(marks) { state, marks ->
                state.copy(
                    favoriteIds = marks.favoriteIds,
                    seasonCounts = marks.seasonCounts,
                    progress = marks.progress,
                    badges = marks.badges,
                )
            }.combine(updater.state(type)) { state, update -> state.copy(update = update) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VodGridUiState())

    val posters: Flow<PagingData<PosterItem>> =
        selection
            .distinctUntilChangedBy {
                it?.let { selection ->
                    Triple(selection.query(), selection.favoritePlaylist, selection.listed)
                }
            }.flatMapLatest { selected ->
                val listed = selected?.listed
                val favoritePlaylist = selected?.favoritePlaylist
                val query = selected?.query()
                when {
                    listed != null -> flowOf(PagingData.from(listed, sourceLoadStates = CompleteLoadStates))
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

    /** « Mettre à jour »: the films or the series alone. */
    fun onUpdate() {
        viewModelScope.launch { updater.start(type) }
    }

    fun onSelectSort(sort: VodSort) {
        viewModelScope.launch { vod.saveSort(type, sort) }
    }

    /** What [pages] reads. */
    data class Query(val playlistId: Long, val categoryRemoteIds: List<String>, val sort: VodSort)

    /** [listed]: the few posters of Nouveautés or Vus récemment, read at once rather than paged. */
    private data class Selection(
        val playlistId: Long,
        val sort: VodSort,
        val vod: VodSelection,
        val listed: List<PosterItem>? = null,
    ) {
        val favoritePlaylist get() = playlistId.takeIf { vod.selected == BrowseCategory.Favorites }

        fun query() =
            vod.selected
                ?.takeUnless { it in BuiltIn }
                ?.let { Query(playlistId, it.remoteIds, sort) }
    }

    private fun count(selection: Selection?): Flow<Int> {
        val query = selection?.query()
        val favoritePlaylist = selection?.favoritePlaylist
        return when {
            selection?.listed != null -> flowOf(selection.listed.size)
            favoritePlaylist != null -> favorites.favoriteTitleCount(favoritePlaylist, kind)
            query != null -> vod.count(query.playlistId, type, query.categoryRemoteIds)
            else -> flowOf(0)
        }
    }

    /** Nouveautés or Vus récemment as one short list; null for the other categories. */
    private fun listedPosters(playlistId: Long, category: BrowseCategory?): Flow<List<PosterItem>>? =
        when (category) {
            VodSelection.Newest -> titles(browse::newestMovies, browse::newestSeries, playlistId, HomeRows.NEWEST_LIMIT)
            BrowseCategory.Recent -> titles(browse::recentMovies, browse::recentSeries, playlistId, RECENT_LIMIT)
            else -> null
        }

    private fun titles(
        movies: (Long, Int) -> Flow<List<Movie>>,
        series: (Long, Int) -> Flow<List<Series>>,
        playlistId: Long,
        limit: Int,
    ): Flow<List<PosterItem>> =
        when (kind) {
            TitleKind.MOVIE -> movies(playlistId, limit).map { titles -> titles.map { it.toPoster() } }
            TitleKind.SERIES -> series(playlistId, limit).map { titles -> titles.map { it.toPoster() } }
        }

    private fun favoritePages(playlistId: Long): Flow<PagingData<PosterItem>> =
        when (kind) {
            TitleKind.MOVIE -> favorites.favoriteMovies(playlistId).map { page -> page.map { it.toPoster() } }
            TitleKind.SERIES -> favorites.favoriteSeries(playlistId).map { page -> page.map { it.toPoster() } }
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

    private fun BrowseSession.sortOf(kind: TitleKind) =
        when (kind) {
            TitleKind.MOVIE -> preferences.movieSort
            TitleKind.SERIES -> preferences.seriesSort
        }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val RECENT_LIMIT = 40

        val BuiltIn = setOf(BrowseCategory.Favorites, BrowseCategory.Recent, VodSelection.Newest)

        private val Complete = LoadState.NotLoading(endOfPaginationReached = true)
        val CompleteLoadStates = LoadStates(Complete, Complete, Complete)

        /** An empty list that says it is complete, so the grid shows « nothing here » rather than loading. */
        val NoPosters = PagingData.from(emptyList<PosterItem>(), sourceLoadStates = CompleteLoadStates)
    }
}
