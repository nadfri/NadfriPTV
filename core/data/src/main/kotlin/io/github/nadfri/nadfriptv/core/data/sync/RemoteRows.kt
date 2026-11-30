package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.common.sortName
import io.github.nadfri.nadfriptv.core.database.entity.CategoryEntity
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.network.RemoteCategory
import io.github.nadfri.nadfriptv.core.network.RemoteChannel
import io.github.nadfri.nadfriptv.core.network.RemoteEpisode
import io.github.nadfri.nadfriptv.core.network.RemoteMovie
import io.github.nadfri.nadfriptv.core.network.RemoteSeries

/** A category with its place in the provider's list: moving it counts as a change. */
internal data class PositionedCategory(val position: Int, val category: RemoteCategory)

/** An episode tied to its series row. */
internal data class EpisodeRow(val seriesId: Long, val episode: RemoteEpisode)

internal fun PositionedCategory.toEntity(playlistId: Long, type: ContentType, id: Long) =
    CategoryEntity(
        id = id,
        playlistId = playlistId,
        type = type,
        remoteId = category.remoteId,
        name = category.name,
        position = position,
        contentHash = hashCode(),
    )

internal fun RemoteChannel.toEntity(playlistId: Long, id: Long) =
    ChannelEntity(
        id = id,
        playlistId = playlistId,
        remoteId = remoteId,
        name = name,
        number = number,
        logoUrl = logoUrl,
        categoryRemoteId = categoryRemoteId,
        epgChannelId = epgChannelId,
        streamUrl = streamUrl,
        containerExtension = containerExtension,
        contentHash = hashCode(),
    )

internal fun RemoteMovie.toEntity(playlistId: Long, id: Long) =
    MovieEntity(
        id = id,
        playlistId = playlistId,
        remoteId = remoteId,
        name = name,
        categoryRemoteId = categoryRemoteId,
        posterUrl = posterUrl,
        rating = rating,
        year = year,
        addedAt = addedAt,
        streamUrl = streamUrl,
        containerExtension = containerExtension,
        contentHash = hashCode(),
        sortName = name.sortName(),
    )

internal fun RemoteSeries.toEntity(playlistId: Long, id: Long) =
    SeriesEntity(
        id = id,
        playlistId = playlistId,
        remoteId = remoteId,
        name = name,
        categoryRemoteId = categoryRemoteId,
        posterUrl = posterUrl,
        rating = rating,
        year = year,
        lastModifiedAt = lastModifiedAt,
        contentHash = hashCode(),
        sortName = name.sortName(),
    )

internal fun EpisodeRow.toEntity(id: Long) =
    EpisodeEntity(
        id = id,
        seriesId = seriesId,
        remoteId = episode.remoteId,
        season = episode.season,
        number = episode.number,
        title = episode.title,
        durationSeconds = episode.durationSeconds,
        plot = episode.plot,
        streamUrl = episode.streamUrl,
        containerExtension = episode.containerExtension,
        contentHash = hashCode(),
        imageUrl = episode.imageUrl,
    )
