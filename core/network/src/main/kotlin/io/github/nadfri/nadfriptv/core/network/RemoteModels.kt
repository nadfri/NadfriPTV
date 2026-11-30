package io.github.nadfri.nadfriptv.core.network

import io.github.nadfri.nadfriptv.core.model.SeriesDetails

/*
 * What a playlist source (Xtream server or M3U file) gives, before it is written to the database.
 * Stream links may embed credentials: never log these objects.
 */

data class RemoteCategory(val remoteId: String, val name: String)

data class RemoteChannel(
    val remoteId: String,
    val name: String,
    val number: Int?,
    val logoUrl: String?,
    val categoryRemoteId: String?,
    val epgChannelId: String?,
    /** Full link for M3U entries; null for Xtream, whose links are rebuilt from the credentials. */
    val streamUrl: String?,
    val containerExtension: String?,
)

data class RemoteMovie(
    val remoteId: String,
    val name: String,
    val categoryRemoteId: String?,
    val posterUrl: String?,
    val rating: Float?,
    val year: Int?,
    val addedAt: Long?,
    val streamUrl: String?,
    val containerExtension: String?,
)

data class RemoteSeries(
    val remoteId: String,
    val name: String,
    val categoryRemoteId: String?,
    val posterUrl: String?,
    val rating: Float?,
    val year: Int?,
    val lastModifiedAt: Long?,
)

data class RemoteEpisode(
    val remoteId: String,
    val season: Int,
    val number: Int,
    val title: String,
    val durationSeconds: Int?,
    val plot: String?,
    val streamUrl: String?,
    val containerExtension: String?,
    val imageUrl: String? = null,
)

/** What `get_series_info` gives: the detail sheet, when the panel has one, and every episode. */
data class RemoteSeriesInfo(val details: SeriesDetails?, val episodes: List<RemoteEpisode>)
