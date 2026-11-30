package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.FtsQuery
import io.github.nadfri.nadfriptv.core.database.dao.CategoryDao
import io.github.nadfri.nadfriptv.core.database.dao.ChannelDao
import io.github.nadfri.nadfriptv.core.database.dao.EpgDao
import io.github.nadfri.nadfriptv.core.database.dao.EpisodeDao
import io.github.nadfri.nadfriptv.core.database.dao.MAX_SQL_VARIABLES
import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

data class SearchResults(val channels: List<Channel>, val movies: List<Movie>, val series: List<Series>) {
    val isEmpty get() = channels.isEmpty() && movies.isEmpty() && series.isEmpty()
}

/**
 * Read side of the catalogue. Everything comes from the local database, so the screens work
 * offline and never wait for the network.
 */
class CatalogRepository
    @Inject
    internal constructor(
        private val categories: CategoryDao,
        private val channels: ChannelDao,
        private val movies: MovieDao,
        private val series: SeriesDao,
        private val episodes: EpisodeDao,
        private val epg: EpgDao,
    ) {
        fun categories(playlistId: Long, type: ContentType): Flow<List<Category>> =
            categories.observe(playlistId, type).map { list -> list.map { it.toModel() } }

        fun channels(playlistId: Long, categoryRemoteId: String): Flow<List<Channel>> =
            channels.observeByCategory(playlistId, categoryRemoteId).map { list -> list.map { it.toModel() } }

        fun movies(playlistId: Long, categoryRemoteId: String): Flow<List<Movie>> =
            movies.observeByCategory(playlistId, categoryRemoteId).map { list -> list.map { it.toModel() } }

        fun recentlyAddedMovies(playlistId: Long, limit: Int): Flow<List<Movie>> =
            movies.observeRecentlyAdded(playlistId, limit).map { list -> list.map { it.toModel() } }

        /** Channels of several categories at once: the quality variants of one category shown as one. */
        fun channels(playlistId: Long, categoryRemoteIds: List<String>): Flow<List<Channel>> =
            channels.observeByCategories(playlistId, categoryRemoteIds).map { list -> list.map { it.toModel() } }

        fun topRatedMovies(playlistId: Long, limit: Int): Flow<List<Movie>> =
            movies.observeTopRated(playlistId, limit).map { list -> list.map { it.toModel() } }

        /** Series by last provider update: new episodes bring a series back to the top. */
        fun recentlyUpdatedSeries(playlistId: Long, limit: Int): Flow<List<Series>> =
            series.observeRecentlyUpdated(playlistId, limit).map { list -> list.map { it.toModel() } }

        fun topRatedSeries(playlistId: Long, limit: Int): Flow<List<Series>> =
            series.observeTopRated(playlistId, limit).map { list -> list.map { it.toModel() } }

        /**
         * Guide programmes of [epgChannelIds] overlapping [from, to), sorted by start. Queried in
         * chunks: old Android versions limit the number of values in one statement.
         */
        fun guide(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long): Flow<List<EpgProgram>> {
            val chunks = epgChannelIds.distinct().chunked(GUIDE_IDS_PER_QUERY)
            if (chunks.isEmpty()) return flowOf(emptyList())
            return combine(chunks.map { epg.observeBetween(playlistId, it, from, to) }) { parts ->
                parts.flatMap { part -> part.map { it.toModel() } }
            }
        }

        fun series(playlistId: Long, categoryRemoteId: String): Flow<List<Series>> =
            series.observeByCategory(playlistId, categoryRemoteId).map { list -> list.map { it.toModel() } }

        fun episodes(seriesId: Long): Flow<List<Episode>> =
            episodes.observeForSeries(seriesId).map { list -> list.map { it.toModel() } }

        private companion object {
            const val GUIDE_IDS_PER_QUERY = MAX_SQL_VARIABLES - 3
        }

        /** Accent- and case-insensitive prefix search in names, [limit] results per type. */
        suspend fun search(playlistId: Long, text: String, limit: Int): SearchResults {
            val query = FtsQuery.from(text) ?: return SearchResults(emptyList(), emptyList(), emptyList())
            return SearchResults(
                channels = channels.search(playlistId, query, limit).map { it.toModel() },
                movies = movies.search(playlistId, query, limit).map { it.toModel() },
                series = series.search(playlistId, query, limit).map { it.toModel() },
            )
        }
    }
