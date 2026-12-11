package io.github.nadfri.nadfriptv.feature.home

import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.HomeContent
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.Series
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class FakeBrowse : BrowseRepository {
    override val session = MutableStateFlow<BrowseSession?>(null)
    val home = MutableStateFlow(HomeContent())
    val homeRequests = mutableListOf<Pair<Long, Int>>()

    override fun home(playlistId: Long, rowSize: Int): Flow<HomeContent> {
        homeRequests += playlistId to rowSize
        return home
    }

    override fun newestMovies(playlistId: Long, limit: Int) = home.map { it.newMovies.take(limit) }

    override fun newestSeries(playlistId: Long, limit: Int) = home.map { it.newSeries.take(limit) }

    override fun recentMovies(playlistId: Long, limit: Int) = flowOf(emptyList<Movie>())

    override fun recentSeries(playlistId: Long, limit: Int) = flowOf(emptyList<Series>())

    override fun recentChannels(playlistId: Long, limit: Int) = flowOf(emptyList<Channel>())

    override fun liveCategories(playlistId: Long) = flowOf(emptyList<io.github.nadfri.nadfriptv.core.model.Category>())

    override fun liveCategorySettings(playlistId: Long) = flowOf(CategorySettings())

    override fun channels(playlistId: Long, categoryRemoteIds: List<String>) =
        flowOf(emptyList<io.github.nadfri.nadfriptv.core.model.Channel>())

    override fun guide(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long) =
        flowOf(emptyList<io.github.nadfri.nadfriptv.core.model.EpgProgram>())
}

internal class FakeSync : CatalogSyncController {
    val status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val started = mutableListOf<Playlist>()

    override fun syncNow(playlist: Playlist, only: ContentType?) {
        started += playlist
    }

    override fun status(playlistId: Long): Flow<SyncStatus> = status
}
