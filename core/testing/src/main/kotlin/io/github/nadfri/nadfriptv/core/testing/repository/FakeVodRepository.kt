package io.github.nadfri.nadfriptv.core.testing.repository

import androidx.paging.PagingData
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.model.VodSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Titles kept in memory; each page request is recorded so tests see which category and sort were read. */
class FakeVodRepository(private val browse: FakeBrowseRepository? = null) : VodRepository {
    val categories = MutableStateFlow<List<Category>>(emptyList())
    val settings = MutableStateFlow(CategorySettings())
    val movies = MutableStateFlow<List<Movie>>(emptyList())
    val series = MutableStateFlow<List<Series>>(emptyList())
    val seasonCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val positions = MutableStateFlow<List<PlaybackPosition>>(emptyList())
    val pageRequests = mutableListOf<Triple<ContentType, List<String>, VodSort>>()

    override fun categories(playlistId: Long, type: ContentType) =
        categories.map { list -> list.filter { it.type == type } }

    override fun categorySettings(playlistId: Long, type: ContentType): Flow<CategorySettings> = settings

    override fun movies(playlistId: Long, categoryRemoteIds: List<String>, sort: VodSort): Flow<PagingData<Movie>> {
        pageRequests += Triple(ContentType.MOVIE, categoryRemoteIds, sort)
        return movies.map { list -> PagingData.from(list.filter { it.categoryRemoteId in categoryRemoteIds }) }
    }

    override fun series(playlistId: Long, categoryRemoteIds: List<String>, sort: VodSort): Flow<PagingData<Series>> {
        pageRequests += Triple(ContentType.SERIES, categoryRemoteIds, sort)
        return series.map { list -> PagingData.from(list.filter { it.categoryRemoteId in categoryRemoteIds }) }
    }

    /** What « Voir tout » asked for. */
    val allRequests = mutableListOf<Pair<ContentType, TitleRanking>>()

    override fun allMovies(playlistId: Long, ranking: TitleRanking): Flow<PagingData<Movie>> {
        allRequests += ContentType.MOVIE to ranking
        return movies.map { PagingData.from(it) }
    }

    override fun allSeries(playlistId: Long, ranking: TitleRanking): Flow<PagingData<Series>> {
        allRequests += ContentType.SERIES to ranking
        return series.map { PagingData.from(it) }
    }

    override fun count(playlistId: Long, type: ContentType, categoryRemoteIds: List<String>): Flow<Int> =
        when (type) {
            ContentType.MOVIE -> movies.map { list -> list.count { it.categoryRemoteId in categoryRemoteIds } }
            ContentType.SERIES -> series.map { list -> list.count { it.categoryRemoteId in categoryRemoteIds } }
            ContentType.LIVE -> flowOf(0)
        }

    override fun seasonCounts(playlistId: Long): Flow<Map<Long, Int>> = seasonCounts

    override fun positions(type: ContentType): Flow<List<PlaybackPosition>> =
        positions.map { list -> list.filter { it.contentType == type } }

    /** Stored in the fake session, like the real repository stores it in the preferences. */
    override suspend fun saveSort(type: ContentType, sort: VodSort) {
        val session = browse?.session ?: return
        val current = session.value ?: return
        val preferences =
            if (type == ContentType.SERIES) {
                current.preferences.copy(seriesSort = sort)
            } else {
                current.preferences.copy(movieSort = sort)
            }
        session.value = current.copy(preferences = preferences)
    }
}
