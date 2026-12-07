package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.datastore.CategorySettingsDataSource
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.domain.browse.HomeRows
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/** The playlist being watched, with the user's settings. */
data class BrowseSession(val playlist: Playlist, val preferences: UserPreferences)

/** What the Home rows show, each list already sorted and limited. */
data class HomeContent(
    /** Latest playback positions first; whether each one is worth resuming is a domain rule. */
    val history: List<HistoryEntry> = emptyList(),
    val newMovies: List<Movie> = emptyList(),
    val newSeries: List<Series> = emptyList(),
    /** The best rated, up to [HomeRows.TOP_POOL]: Home draws its row of the day among them. */
    val topMovies: List<Movie> = emptyList(),
    val topSeries: List<Series> = emptyList(),
    /** How many titles each « Voir tout » lists, for its card. */
    val seeAll: SeeAllCounts = SeeAllCounts(),
)

/** How many titles each « Voir tout » of Home lists: every film or series, or only the rated ones. */
data class SeeAllCounts(
    val movies: Int = 0,
    val ratedMovies: Int = 0,
    val series: Int = 0,
    val ratedSeries: Int = 0,
)

/**
 * What Accueil, TV en direct and Guide TV read, all from the local database. An interface so their
 * ViewModels are tested with fakes.
 */
interface BrowseRepository {
    /** Null until a playlist is active. Emits again after each sync (its `lastSyncAt` changes). */
    val session: Flow<BrowseSession?>

    fun home(playlistId: Long, rowSize: Int): Flow<HomeContent>

    fun newestMovies(playlistId: Long, limit: Int): Flow<List<Movie>>

    fun newestSeries(playlistId: Long, limit: Int): Flow<List<Series>>

    /** « Vus récemment »: what was played lately, the latest first. */
    fun recentMovies(playlistId: Long, limit: Int): Flow<List<Movie>>

    fun recentSeries(playlistId: Long, limit: Int): Flow<List<Series>>

    fun recentChannels(playlistId: Long, limit: Int): Flow<List<Channel>>

    fun liveCategories(playlistId: Long): Flow<List<Category>>

    fun liveCategorySettings(playlistId: Long): Flow<CategorySettings>

    fun channels(playlistId: Long, categoryRemoteIds: List<String>): Flow<List<Channel>>

    fun guide(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long): Flow<List<EpgProgram>>
}

internal class RoomBrowseRepository
    @Inject
    constructor(
        private val preferences: UserPreferencesDataSource,
        private val categorySettings: CategorySettingsDataSource,
        private val playlists: PlaylistRepository,
        private val catalog: CatalogRepository,
        private val seeAll: SeeAllCounter,
        private val history: WatchHistoryRepository,
        private val guide: GuideRepository,
    ) : BrowseRepository {
        override val session: Flow<BrowseSession?> =
            combine(preferences.preferences, playlists.all) { prefs, all ->
                all.firstOrNull { it.id == prefs.activePlaylistId }?.let { BrowseSession(it, prefs) }
            }.distinctUntilChanged()

        override fun home(playlistId: Long, rowSize: Int): Flow<HomeContent> =
            combine(
                history.recent(playlistId),
                // A few more than the row: the pile of its « Voir tout » card.
                newestMovies(playlistId, rowSize + HomeRows.PEEK),
                newestSeries(playlistId, rowSize + HomeRows.PEEK),
                // The pool « Les mieux notés » draws from each day, not just one row.
                catalog.topRatedMovies(playlistId, HomeRows.TOP_POOL),
                catalog.topRatedSeries(playlistId, HomeRows.TOP_POOL),
                ::HomeContent,
            ).combine(seeAll.counts(playlistId)) { content, counts -> content.copy(seeAll = counts) }

        override fun newestMovies(playlistId: Long, limit: Int) = catalog.recentlyAddedMovies(playlistId, limit)

        override fun newestSeries(playlistId: Long, limit: Int) = catalog.recentlyUpdatedSeries(playlistId, limit)

        override fun recentMovies(playlistId: Long, limit: Int) = history.recentMovies(playlistId, limit)

        override fun recentSeries(playlistId: Long, limit: Int) = history.recentSeries(playlistId, limit)

        override fun recentChannels(playlistId: Long, limit: Int) = history.recentChannels(playlistId, limit)

        override fun liveCategories(playlistId: Long) = catalog.categories(playlistId, ContentType.LIVE)

        override fun liveCategorySettings(playlistId: Long) = categorySettings.settings(playlistId, ContentType.LIVE)

        override fun channels(playlistId: Long, categoryRemoteIds: List<String>) =
            catalog.channels(playlistId, categoryRemoteIds)

        override fun guide(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long) =
            guide.programs(playlistId, epgChannelIds, from, to)
    }
