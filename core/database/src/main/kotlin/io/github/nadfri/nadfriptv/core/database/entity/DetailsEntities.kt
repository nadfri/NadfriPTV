package io.github.nadfri.nadfriptv.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * The provider's sheet of a movie, kept from the last time it was opened: the next opening shows its
 * backdrop and summary at once, before the provider answers. Removed with the movie.
 */
@Entity(
    tableName = "movie_details",
    foreignKeys = [ForeignKey(MovieEntity::class, ["id"], ["movieId"], onDelete = ForeignKey.CASCADE)],
)
data class MovieDetailsEntity(
    @PrimaryKey val movieId: Long,
    val plot: String?,
    val genre: String?,
    val director: String?,
    val cast: String?,
    val durationSeconds: Int?,
    val backdropUrl: String?,
    val trailerYoutubeId: String?,
    val tmdbId: String?,
)

/** The provider's sheet of a series, kept like [MovieDetailsEntity]. Removed with the series. */
@Entity(
    tableName = "series_details",
    foreignKeys = [ForeignKey(SeriesEntity::class, ["id"], ["seriesId"], onDelete = ForeignKey.CASCADE)],
)
data class SeriesDetailsEntity(
    @PrimaryKey val seriesId: Long,
    val plot: String?,
    val genre: String?,
    val director: String?,
    val cast: String?,
    val backdropUrl: String?,
    val trailerYoutubeId: String? = null,
)
