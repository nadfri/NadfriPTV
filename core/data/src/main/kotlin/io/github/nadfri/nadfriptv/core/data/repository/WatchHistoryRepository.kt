package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.dao.ChannelDao
import io.github.nadfri.nadfriptv.core.database.dao.EpisodeDao
import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.PlaybackPositionDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * What the user played lately, with the movie or episode it refers to. The rules (what counts as
 * « in progress », the order) stay in `core:domain`; this only joins positions to the catalogue.
 */
class WatchHistoryRepository
    @Inject
    internal constructor(
        private val positions: PlaybackPositionDao,
        private val movies: MovieDao,
        private val series: SeriesDao,
        private val episodes: EpisodeDao,
        private val channels: ChannelDao,
    ) {
        /** « Vus récemment » of Films, Séries and TV en direct: each title or channel once, the latest first. */
        fun recentMovies(playlistId: Long, limit: Int): Flow<List<Movie>> =
            movies.observeRecentlyWatched(playlistId, limit).map { list -> list.map { it.toModel() } }

        fun recentSeries(playlistId: Long, limit: Int): Flow<List<Series>> =
            series.observeRecentlyWatched(playlistId, limit).map { list -> list.map { it.toModel() } }

        fun recentChannels(playlistId: Long, limit: Int): Flow<List<Channel>> =
            channels.observeRecentlyWatched(playlistId, limit).map { list -> list.map { it.toModel() } }

        /**
         * The [scan] latest positions of the playlist, latest first. An episode's position is stored
         * as [ContentType.SERIES] with the episode id. Positions whose content left the catalogue
         * (removed by the provider) are skipped.
         */
        fun recent(playlistId: Long, scan: Int = DEFAULT_SCAN): Flow<List<HistoryEntry>> =
            positions.observeRecent(scan).map { list ->
                list.mapNotNull { entity ->
                    val position = entity.toModel()
                    when (position.contentType) {
                        ContentType.MOVIE ->
                            movies.get(position.contentId)?.takeIf { it.playlistId == playlistId }?.let {
                                HistoryEntry.MovieEntry(it.toModel(), position)
                            }
                        ContentType.SERIES -> episodeEntry(playlistId, position)
                        ContentType.LIVE -> null
                    }
                }
            }

        private suspend fun episodeEntry(
            playlistId: Long,
            position: PlaybackPosition,
        ): HistoryEntry.EpisodeEntry? {
            val episode = episodes.get(position.contentId) ?: return null
            val show = series.get(episode.seriesId)?.takeIf { it.playlistId == playlistId }
            return show?.let { HistoryEntry.EpisodeEntry(it.toModel(), episode.toModel(), position) }
        }

        private companion object {
            const val DEFAULT_SCAN = 100
        }
    }
