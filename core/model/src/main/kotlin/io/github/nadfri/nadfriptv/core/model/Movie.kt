package io.github.nadfri.nadfriptv.core.model

data class Movie(
    val id: Long,
    val playlistId: Long,
    val name: String,
    val categoryRemoteId: String?,
    val posterUrl: String?,
    /** Rating out of 10, when the provider gives one. */
    val rating: Float?,
    val year: Int?,
    /** When the provider added it, in epoch milliseconds. */
    val addedAt: Long?,
    val stream: StreamLocator,
)

/** Detail sheet, loaded on demand when the user opens a movie (never during a sync). */
data class MovieDetails(
    val plot: String?,
    val genre: String?,
    val director: String?,
    val cast: String?,
    val durationSeconds: Int?,
    val backdropUrl: String?,
    val trailerYoutubeId: String?,
    val tmdbId: String?,
)
