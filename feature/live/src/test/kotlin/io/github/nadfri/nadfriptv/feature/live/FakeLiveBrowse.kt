package io.github.nadfri.nadfriptv.feature.live

import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.HomeContent
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

/** Categories, channels and guide of one playlist, held in memory. */
internal class FakeLiveBrowse : BrowseRepository {
    override val session = MutableStateFlow<BrowseSession?>(null)
    val categories = MutableStateFlow<List<Category>>(emptyList())
    val settings = MutableStateFlow(CategorySettings())
    val channels = MutableStateFlow<List<Channel>>(emptyList())
    val programs = MutableStateFlow<List<EpgProgram>>(emptyList())
    val recent = MutableStateFlow<List<Channel>>(emptyList())
    val guideWindows = mutableListOf<Pair<Long, Long>>()

    override fun home(playlistId: Long, rowSize: Int): Flow<HomeContent> = emptyFlow()

    override fun newestMovies(playlistId: Long, limit: Int): Flow<List<Movie>> = emptyFlow()

    override fun newestSeries(playlistId: Long, limit: Int): Flow<List<Series>> = emptyFlow()

    override fun recentMovies(playlistId: Long, limit: Int): Flow<List<Movie>> = emptyFlow()

    override fun recentSeries(playlistId: Long, limit: Int): Flow<List<Series>> = emptyFlow()

    override fun recentChannels(playlistId: Long, limit: Int) = recent.map { it.take(limit) }

    override fun liveCategories(playlistId: Long) = categories

    override fun liveCategorySettings(playlistId: Long) = settings

    override fun channels(playlistId: Long, categoryRemoteIds: List<String>) =
        channels.map { all -> all.filter { it.categoryRemoteId in categoryRemoteIds } }

    override fun guide(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long): Flow<List<EpgProgram>> {
        guideWindows += from to to
        return programs.map { all ->
            all.filter { it.epgChannelId in epgChannelIds && it.endAt > from && it.startAt < to }
        }
    }

    companion object {
        fun category(remoteId: String, name: String, position: Int) =
            Category(position.toLong(), 1, ContentType.LIVE, remoteId, name, position)

        fun channel(id: Long, name: String, category: String, epg: String? = null) =
            Channel(id, 1, name, id.toInt(), null, category, epg, StreamLocator.Direct("http://example.test/$id"))
    }
}
