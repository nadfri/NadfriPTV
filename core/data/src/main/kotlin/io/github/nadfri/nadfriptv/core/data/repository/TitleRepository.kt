package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.data.sync.CatalogSyncer
import io.github.nadfri.nadfriptv.core.database.dao.EpisodeDao
import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.PlaybackPositionDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.SeriesDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * What the movie and series sheets read: the title from the database, its sheet from the provider
 * (loaded when it is opened, and kept to show it at once the next time), and where the user stopped.
 * An interface so the sheets are tested with fakes.
 */
interface TitleRepository {
    fun movie(id: Long): Flow<Movie?>

    /**
     * From the provider, and kept for [savedMovieDetails]; null when it has none (M3U). Throws a
     * `CatalogException` when unreachable.
     */
    suspend fun movieDetails(movie: Movie): MovieDetails?

    /** The sheet kept from the last opening of the movie, null when it was never opened. */
    suspend fun savedMovieDetails(movieId: Long): MovieDetails?

    /** Best rated titles of the same category, for « Dans la même veine ». */
    fun similarMovies(movie: Movie, limit: Int): Flow<List<Movie>>

    fun series(id: Long): Flow<Series?>

    fun episodes(seriesId: Long): Flow<List<Episode>>

    /**
     * Asks the provider for the episodes and the sheet of a series, both stored: they stay available
     * offline, and the sheet is shown at once the next time ([savedSeriesDetails]). Throws a
     * `CatalogException` when unreachable.
     */
    suspend fun refreshSeries(seriesId: Long): SeriesDetails?

    /** The sheet kept from the last opening of the series, null when it was never opened. */
    suspend fun savedSeriesDetails(seriesId: Long): SeriesDetails?

    fun position(type: ContentType, contentId: Long): Flow<PlaybackPosition?>

    fun episodePositions(seriesId: Long): Flow<List<PlaybackPosition>>
}

internal class RoomTitleRepository
    @Inject
    constructor(
        private val movies: MovieDao,
        private val series: SeriesDao,
        private val episodes: EpisodeDao,
        private val positions: PlaybackPositionDao,
        private val playback: PlaybackRepository,
        private val syncer: CatalogSyncer,
    ) : TitleRepository {
        override fun movie(id: Long) = movies.observe(id).map { it?.toModel() }

        override suspend fun movieDetails(movie: Movie): MovieDetails? =
            playback.movieDetails(movie.playlistId, movie.stream)?.also { movies.saveDetails(it.toEntity(movie.id)) }

        override suspend fun savedMovieDetails(movieId: Long) = movies.details(movieId)?.toModel()

        override fun similarMovies(movie: Movie, limit: Int): Flow<List<Movie>> {
            val category = movie.categoryRemoteId ?: return flowOf(emptyList())
            return movies
                .observeSimilar(movie.playlistId, category, movie.id, limit)
                .map { list -> list.map { it.toModel() } }
        }

        override fun series(id: Long) = series.observe(id).map { it?.toModel() }

        override fun episodes(seriesId: Long) =
            episodes.observeForSeries(seriesId).map { list -> list.map { it.toModel() } }

        override suspend fun refreshSeries(seriesId: Long): SeriesDetails? =
            syncer.syncEpisodes(seriesId).details?.also { series.saveDetails(it.toEntity(seriesId)) }

        override suspend fun savedSeriesDetails(seriesId: Long) = series.details(seriesId)?.toModel()

        override fun position(type: ContentType, contentId: Long) =
            positions.observe(type, contentId).map { it?.toModel() }

        override fun episodePositions(seriesId: Long) =
            positions.observeForSeries(seriesId).map { list -> list.map { it.toModel() } }
    }
