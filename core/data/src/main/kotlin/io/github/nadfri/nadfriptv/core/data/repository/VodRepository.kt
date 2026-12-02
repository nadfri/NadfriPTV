package io.github.nadfri.nadfriptv.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.map
import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.PlaybackPositionDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.datastore.CategorySettingsDataSource
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.model.VodSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * What the Films and Séries grids read: their categories, and the titles of a category one page at a
 * time in the chosen sort. An interface so their ViewModels are tested with fakes.
 */
interface VodRepository {
    fun categories(playlistId: Long, type: ContentType): Flow<List<Category>>

    fun categorySettings(playlistId: Long, type: ContentType): Flow<CategorySettings>

    fun movies(playlistId: Long, categoryRemoteIds: List<String>, sort: VodSort): Flow<PagingData<Movie>>

    fun series(playlistId: Long, categoryRemoteIds: List<String>, sort: VodSort): Flow<PagingData<Series>>

    /** Every film of the playlist, whatever its category (« Voir tout » on Home). */
    fun allMovies(playlistId: Long, ranking: TitleRanking): Flow<PagingData<Movie>>

    /** Every series of the playlist, whatever its category. */
    fun allSeries(playlistId: Long, ranking: TitleRanking): Flow<PagingData<Series>>

    /** How many titles the category holds, for « Thriller · 412 films ». */
    fun count(playlistId: Long, type: ContentType, categoryRemoteIds: List<String>): Flow<Int>

    /** Remembers the sort of the Films ([ContentType.MOVIE]) or Séries grid. */
    suspend fun saveSort(type: ContentType, sort: VodSort)

    /** Seasons of each series whose sheet was opened, by series id; the others are unknown. */
    fun seasonCounts(playlistId: Long): Flow<Map<Long, Int>>

    /** Where each started film or episode of [type] was left, for the bars under the posters. */
    fun positions(type: ContentType): Flow<List<PlaybackPosition>>
}

internal class RoomVodRepository
    @Inject
    constructor(
        private val catalog: CatalogRepository,
        private val categorySettings: CategorySettingsDataSource,
        private val preferences: UserPreferencesDataSource,
        private val movies: MovieDao,
        private val series: SeriesDao,
        private val positions: PlaybackPositionDao,
    ) : VodRepository {
        override fun categories(playlistId: Long, type: ContentType) = catalog.categories(playlistId, type)

        override fun categorySettings(playlistId: Long, type: ContentType) = categorySettings.settings(playlistId, type)

        override fun movies(playlistId: Long, categoryRemoteIds: List<String>, sort: VodSort): Flow<PagingData<Movie>> =
            pages {
                when (sort) {
                    VodSort.NEWEST -> movies.pageNewest(playlistId, categoryRemoteIds)
                    VodSort.TOP_RATED -> movies.pageTopRated(playlistId, categoryRemoteIds)
                    VodSort.ALPHABETICAL -> movies.pageAlphabetical(playlistId, categoryRemoteIds)
                }
            }.map { page -> page.map { it.toModel() } }

        override fun series(
            playlistId: Long,
            categoryRemoteIds: List<String>,
            sort: VodSort,
        ): Flow<PagingData<Series>> =
            pages {
                when (sort) {
                    VodSort.NEWEST -> series.pageNewest(playlistId, categoryRemoteIds)
                    VodSort.TOP_RATED -> series.pageTopRated(playlistId, categoryRemoteIds)
                    VodSort.ALPHABETICAL -> series.pageAlphabetical(playlistId, categoryRemoteIds)
                }
            }.map { page -> page.map { it.toModel() } }

        override fun allMovies(playlistId: Long, ranking: TitleRanking): Flow<PagingData<Movie>> =
            pages {
                when (ranking) {
                    TitleRanking.NEWEST -> movies.pageAllNewest(playlistId)
                    TitleRanking.TOP_RATED -> movies.pageAllTopRated(playlistId)
                }
            }.map { page -> page.map { it.toModel() } }

        override fun allSeries(playlistId: Long, ranking: TitleRanking): Flow<PagingData<Series>> =
            pages {
                when (ranking) {
                    TitleRanking.NEWEST -> series.pageAllNewest(playlistId)
                    TitleRanking.TOP_RATED -> series.pageAllTopRated(playlistId)
                }
            }.map { page -> page.map { it.toModel() } }

        override fun count(playlistId: Long, type: ContentType, categoryRemoteIds: List<String>): Flow<Int> =
            when (type) {
                ContentType.MOVIE -> movies.observeCount(playlistId, categoryRemoteIds)
                ContentType.SERIES -> series.observeCount(playlistId, categoryRemoteIds)
                ContentType.LIVE -> error("Live channels are not in the movie and series grids")
            }

        override suspend fun saveSort(type: ContentType, sort: VodSort) {
            preferences.update {
                when (type) {
                    ContentType.MOVIE -> it.copy(movieSort = sort)
                    ContentType.SERIES -> it.copy(seriesSort = sort)
                    ContentType.LIVE -> it
                }
            }
        }

        override fun seasonCounts(playlistId: Long): Flow<Map<Long, Int>> =
            series.observeSeasonCounts(playlistId).map { counts -> counts.associate { it.seriesId to it.seasons } }

        override fun positions(type: ContentType): Flow<List<PlaybackPosition>> =
            positions.observeOfType(type).map { list -> list.map { it.toModel() } }

        private fun <T : Any> pages(source: () -> PagingSource<Int, T>): Flow<PagingData<T>> =
            Pager(
                PagingConfig(pageSize = PAGE_SIZE, initialLoadSize = PAGE_SIZE * 2, enablePlaceholders = false),
                pagingSourceFactory = source,
            ).flow

        private companion object {
            /** Five posters a row: eight rows a page, about three screens. */
            const val PAGE_SIZE = 40
        }
    }
