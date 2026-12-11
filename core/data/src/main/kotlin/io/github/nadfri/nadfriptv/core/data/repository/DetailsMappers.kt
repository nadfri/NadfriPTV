package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.entity.MovieDetailsEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesDetailsEntity
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.model.SeriesDetails

internal fun MovieDetailsEntity.toModel() =
    MovieDetails(plot, genre, director, cast, durationSeconds, backdropUrl, trailerYoutubeId, tmdbId)

internal fun MovieDetails.toEntity(movieId: Long) =
    MovieDetailsEntity(movieId, plot, genre, director, cast, durationSeconds, backdropUrl, trailerYoutubeId, tmdbId)

internal fun SeriesDetailsEntity.toModel() = SeriesDetails(plot, genre, director, cast, backdropUrl, trailerYoutubeId)

internal fun SeriesDetails.toEntity(seriesId: Long) =
    SeriesDetailsEntity(
        seriesId,
        plot,
        genre,
        director,
        cast,
        backdropUrl,
        trailerYoutubeId,
    )
