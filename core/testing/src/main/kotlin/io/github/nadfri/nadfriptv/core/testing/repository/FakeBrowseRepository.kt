package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.HomeContent
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The session, and live categories and channels for the screens that zap (the player). */
class FakeBrowseRepository : BrowseRepository {
    override val session = MutableStateFlow<BrowseSession?>(null)
    val liveCategories = MutableStateFlow<List<Category>>(emptyList())
    val liveChannels = MutableStateFlow<List<Channel>>(emptyList())
    val movies = MutableStateFlow<List<Movie>>(emptyList())
    val series = MutableStateFlow<List<Series>>(emptyList())

    /** « Vus récemment », the latest first, whatever the playlist. */
    val recentMovies = MutableStateFlow<List<Movie>>(emptyList())
    val recentSeries = MutableStateFlow<List<Series>>(emptyList())
    val recentChannels = MutableStateFlow<List<Channel>>(emptyList())

    fun signIn(playlistId: Long = PLAYLIST_ID, preferences: UserPreferences = UserPreferences()) {
        session.value = BrowseSession(Playlist(playlistId, "Maison", PlaylistKind.XTREAM, lastSyncAt = 1), preferences)
    }

    override fun home(playlistId: Long, rowSize: Int): Flow<HomeContent> = flowOf(HomeContent())

    override fun newestMovies(playlistId: Long, limit: Int) =
        movies.map { list -> list.filter { it.playlistId == playlistId }.sortedByDescending { it.addedAt }.take(limit) }

    override fun newestSeries(playlistId: Long, limit: Int) =
        series.map { list ->
            list.filter { it.playlistId == playlistId }.sortedByDescending { it.lastModifiedAt }.take(limit)
        }

    override fun recentMovies(playlistId: Long, limit: Int) = recentMovies.map { it.take(limit) }

    override fun recentSeries(playlistId: Long, limit: Int) = recentSeries.map { it.take(limit) }

    override fun recentChannels(playlistId: Long, limit: Int) = recentChannels.map { it.take(limit) }

    override fun liveCategories(playlistId: Long): Flow<List<Category>> = liveCategories

    override fun liveCategorySettings(playlistId: Long): Flow<CategorySettings> = flowOf(CategorySettings())

    override fun channels(playlistId: Long, categoryRemoteIds: List<String>): Flow<List<Channel>> =
        liveChannels.map { list -> list.filter { it.categoryRemoteId in categoryRemoteIds } }

    override fun guide(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long): Flow<List<EpgProgram>> =
        flowOf(emptyList())

    companion object {
        const val PLAYLIST_ID = 1L
    }
}
