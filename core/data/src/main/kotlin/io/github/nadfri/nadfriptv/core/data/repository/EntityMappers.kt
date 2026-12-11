package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.entity.CategoryEntity
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpgProgramEntity
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaybackPositionEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaylistEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.StreamLocator

private fun locator(remoteId: String, streamUrl: String?, extension: String?): StreamLocator =
    streamUrl?.let(StreamLocator::Direct) ?: StreamLocator.Xtream(remoteId, extension)

internal fun PlaylistEntity.toModel() =
    Playlist(
        id,
        name,
        kind,
        lastSyncAt,
        buildMap {
            liveSyncAt?.let { put(ContentType.LIVE, it) }
            movieSyncAt?.let { put(ContentType.MOVIE, it) }
            seriesSyncAt?.let { put(ContentType.SERIES, it) }
        },
    )

internal fun CategoryEntity.toModel() = Category(id, playlistId, type, remoteId, name, position)

internal fun ChannelEntity.toModel() =
    Channel(
        id = id,
        playlistId = playlistId,
        name = name,
        number = number,
        logoUrl = logoUrl,
        categoryRemoteId = categoryRemoteId,
        epgChannelId = epgChannelId,
        stream = locator(remoteId, streamUrl, containerExtension),
    )

internal fun MovieEntity.toModel() =
    Movie(
        id = id,
        playlistId = playlistId,
        name = name,
        categoryRemoteId = categoryRemoteId,
        posterUrl = posterUrl,
        rating = rating,
        year = year,
        addedAt = addedAt,
        stream = locator(remoteId, streamUrl, containerExtension),
    )

internal fun SeriesEntity.toModel() =
    Series(id, playlistId, name, categoryRemoteId, posterUrl, rating, year, lastModifiedAt)

internal fun EpisodeEntity.toModel() =
    Episode(
        id = id,
        seriesId = seriesId,
        season = season,
        number = number,
        title = title,
        durationSeconds = durationSeconds,
        plot = plot,
        stream = locator(remoteId, streamUrl, containerExtension),
        imageUrl = imageUrl,
    )

internal fun PlaybackPositionEntity.toModel() =
    PlaybackPosition(
        contentType,
        contentId,
        positionMs,
        durationMs,
        updatedAt,
    )

internal fun PlaybackPosition.toEntity() =
    PlaybackPositionEntity(contentType, contentId, positionMs, durationMs, updatedAt)

internal fun EpgProgramEntity.toModel() = EpgProgram(epgChannelId, startAt, endAt, title, description)
