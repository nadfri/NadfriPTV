package io.github.nadfri.nadfriptv.core.model

data class Series(
    val id: Long,
    val playlistId: Long,
    val name: String,
    val categoryRemoteId: String?,
    val posterUrl: String?,
    /** Rating out of 10, when the provider gives one. */
    val rating: Float?,
    val year: Int?,
    /** Last change announced by the provider, in epoch milliseconds: a hint that episodes were added. */
    val lastModifiedAt: Long?,
)

/** Detail sheet of a series, loaded with its episodes when the user opens it (never during a sync). */
data class SeriesDetails(
    val plot: String?,
    val genre: String?,
    val director: String?,
    val cast: String?,
    val backdropUrl: String?,
    /** The YouTube id of the trailer, when the provider knows it. */
    val trailerYoutubeId: String? = null,
)

data class Season(val number: Int, val episodeCount: Int)

data class Episode(
    val id: Long,
    val seriesId: Long,
    val season: Int,
    val number: Int,
    val title: String,
    val durationSeconds: Int?,
    val plot: String?,
    val stream: StreamLocator,
    /** A still of the episode, when the provider has one. */
    val imageUrl: String? = null,
)
