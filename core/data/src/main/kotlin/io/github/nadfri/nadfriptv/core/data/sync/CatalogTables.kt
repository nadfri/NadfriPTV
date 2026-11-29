package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.database.TransactionRunner
import io.github.nadfri.nadfriptv.core.database.dao.CatalogTableDao
import io.github.nadfri.nadfriptv.core.database.dao.CategoryDao
import io.github.nadfri.nadfriptv.core.database.dao.ChannelDao
import io.github.nadfri.nadfriptv.core.database.dao.EpisodeDao
import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.database.entity.CategoryEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.network.RemoteChannel
import io.github.nadfri.nadfriptv.core.network.RemoteMovie
import io.github.nadfri.nadfriptv.core.network.RemoteSeries
import javax.inject.Inject

/** Builds the [TableSync] of each catalogue table for one playlist. */
internal class CatalogTables
    @Inject
    constructor(
        private val categories: CategoryDao,
        private val channels: ChannelDao,
        private val movies: MovieDao,
        private val series: SeriesDao,
        private val episodes: EpisodeDao,
        private val transactions: TransactionRunner,
    ) {
        fun categories(playlistId: Long, type: ContentType) =
            TableSync<PositionedCategory, CategoryEntity>(
                playlistId,
                CategoriesOfType(categories, type),
                search = null,
                transactions,
                remoteId = { it.category.remoteId },
                toEntity = { item, id -> item.toEntity(playlistId, type, id) },
            )

        fun channels(playlistId: Long) =
            TableSync<RemoteChannel, _>(
                playlistId,
                channels,
                channels,
                transactions,
                RemoteChannel::remoteId,
            ) { item, id -> item.toEntity(playlistId, id) }

        fun movies(playlistId: Long) =
            TableSync<RemoteMovie, _>(
                playlistId,
                movies,
                movies,
                transactions,
                RemoteMovie::remoteId,
            ) { item, id -> item.toEntity(playlistId, id) }

        fun series(playlistId: Long) =
            TableSync<RemoteSeries, _>(
                playlistId,
                series,
                series,
                transactions,
                RemoteSeries::remoteId,
            ) { item, id -> item.toEntity(playlistId, id) }

        /** Episodes of every series of the playlist (M3U). */
        fun episodes(playlistId: Long) =
            TableSync<EpisodeRow, _>(
                playlistId,
                episodes,
                search = null,
                transactions,
                remoteId = { it.episode.remoteId },
            ) { item, id -> item.toEntity(id) }

        /** Episodes of one series (Xtream, loaded when the series is opened). */
        fun episodesOfSeries(seriesId: Long) =
            TableSync<EpisodeRow, _>(
                seriesId,
                EpisodesOfSeries(episodes),
                search = null,
                transactions,
                remoteId = { it.episode.remoteId },
            ) { item, id -> item.toEntity(id) }
    }

/** The category table seen as one table per content type. */
private class CategoriesOfType(private val dao: CategoryDao, private val type: ContentType) :
    CatalogTableDao<CategoryEntity> {
    override suspend fun syncKeys(playlistId: Long) = dao.syncKeys(playlistId, type)

    override suspend fun insertAll(items: List<CategoryEntity>) = dao.insertAll(items)

    override suspend fun updateAll(items: List<CategoryEntity>) = dao.updateAll(items)

    override suspend fun deleteByIds(ids: List<Long>) = dao.deleteByIds(ids)
}

/** The episode table scoped to one series: the "playlist id" given to [TableSync] is the series id. */
private class EpisodesOfSeries(private val dao: EpisodeDao) : CatalogTableDao<EpisodeEntity> by dao {
    override suspend fun syncKeys(playlistId: Long): List<SyncKey> = dao.syncKeysOfSeries(playlistId)
}
