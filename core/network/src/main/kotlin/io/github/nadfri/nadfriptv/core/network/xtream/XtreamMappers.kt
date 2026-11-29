package io.github.nadfri.nadfriptv.core.network.xtream

import io.github.nadfri.nadfriptv.core.model.AccountInfo
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.network.RemoteCategory
import io.github.nadfri.nadfriptv.core.network.RemoteChannel
import io.github.nadfri.nadfriptv.core.network.RemoteEpisode
import io.github.nadfri.nadfriptv.core.network.RemoteMovie
import io.github.nadfri.nadfriptv.core.network.RemoteSeries
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

internal fun XtreamUserInfoDto.toAccountInfo() =
    AccountInfo(
        status = status,
        expiresAt = expDate.toEpochMillis(),
        maxConnections = maxConnections?.toIntOrNull(),
    )

internal fun XtreamCategoryDto.toRemote(): RemoteCategory? {
    return RemoteCategory(remoteId = id ?: return null, name = name.orEmpty())
}

internal fun XtreamLiveDto.toRemote(): RemoteChannel? =
    RemoteChannel(
        remoteId = streamId ?: return null,
        name = name.orEmpty(),
        number = num?.toIntOrNull(),
        logoUrl = icon,
        categoryRemoteId = categoryId,
        epgChannelId = epgChannelId,
        streamUrl = null,
        containerExtension = null,
    )

internal fun XtreamVodDto.toRemote(): RemoteMovie? =
    RemoteMovie(
        remoteId = streamId ?: return null,
        name = name.orEmpty(),
        categoryRemoteId = categoryId,
        posterUrl = icon,
        rating = rating.toRating(),
        year = year.toYear(),
        addedAt = added.toEpochMillis(),
        streamUrl = null,
        containerExtension = extension,
    )

internal fun XtreamSeriesDto.toRemote(): RemoteSeries? =
    RemoteSeries(
        remoteId = seriesId ?: return null,
        name = name.orEmpty(),
        categoryRemoteId = categoryId,
        posterUrl = cover,
        rating = rating.toRating(),
        year = year.toYear() ?: releaseDate.toYear(),
        lastModifiedAt = lastModified.toEpochMillis(),
    )

internal fun XtreamVodInfoBodyDto.toDetails() =
    MovieDetails(
        plot = plot,
        genre = genre,
        director = director,
        cast = cast,
        durationSeconds = durationSecs?.toIntOrNull(),
        backdropUrl =
            when (val value = backdrop) {
                is JsonArray -> (value.firstOrNull() as? JsonPrimitive)?.content
                is JsonPrimitive -> value.content
                else -> null
            }?.takeIf { it.isNotBlank() },
        trailerYoutubeId = trailer,
        tmdbId = tmdbId,
    )

internal fun XtreamEpisodeDto.toRemote(seasonKey: Int?, info: XtreamEpisodeInfoDto?): RemoteEpisode? =
    RemoteEpisode(
        remoteId = id ?: return null,
        season = season?.toIntOrNull() ?: seasonKey ?: 1,
        number = number?.toIntOrNull() ?: 0,
        title = title.orEmpty(),
        durationSeconds = info?.durationSecs?.toIntOrNull(),
        plot = info?.plot,
        streamUrl = null,
        containerExtension = extension,
    )

internal fun XtreamEpgListingDto.toProgram(fallbackChannelId: String): EpgProgram? =
    EpgProgram(
        epgChannelId = channelId ?: epgId ?: fallbackChannelId,
        startAt = start.toEpochMillis() ?: return null,
        endAt = stop.toEpochMillis() ?: return null,
        title = title.decodeBase64OrRaw().orEmpty(),
        description = description.decodeBase64OrRaw(),
    )
