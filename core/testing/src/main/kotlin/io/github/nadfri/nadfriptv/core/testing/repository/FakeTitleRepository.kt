package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.TitleRepository
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.SeriesDetails
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Titles, sheets and positions kept in memory. [failure] makes the provider calls throw it; until
 * [answer] completes, they wait as a slow provider would. Sheets the provider gives are kept, as the
 * real repository does.
 */
class FakeTitleRepository : TitleRepository {
    val movies = MutableStateFlow<List<Movie>>(emptyList())
    val series = MutableStateFlow<List<Series>>(emptyList())
    val episodes = MutableStateFlow<List<Episode>>(emptyList())
    val positions = MutableStateFlow<List<PlaybackPosition>>(emptyList())
    var movieDetails: MovieDetails? = null
    var seriesDetails: SeriesDetails? = null
    var failure: Exception? = null
    var answer: CompletableDeferred<Unit>? = null
    val savedMovieDetails = mutableMapOf<Long, MovieDetails>()
    val savedSeriesDetails = mutableMapOf<Long, SeriesDetails>()
    val refreshed = mutableListOf<Long>()

    override fun movie(id: Long) = movies.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun movieDetails(movie: Movie): MovieDetails? {
        answer?.await()
        failure?.let { throw it }
        return movieDetails?.also { savedMovieDetails[movie.id] = it }
    }

    override suspend fun savedMovieDetails(movieId: Long) = savedMovieDetails[movieId]

    override fun similarMovies(movie: Movie, limit: Int): Flow<List<Movie>> =
        movies.map { list ->
            list.filter { it.id != movie.id && it.categoryRemoteId == movie.categoryRemoteId }.take(limit)
        }

    override fun series(id: Long) = series.map { list -> list.firstOrNull { it.id == id } }

    override fun episodes(seriesId: Long) = episodes.map { list -> list.filter { it.seriesId == seriesId } }

    override suspend fun refreshSeries(seriesId: Long): SeriesDetails? {
        refreshed += seriesId
        answer?.await()
        failure?.let { throw it }
        return seriesDetails?.also { savedSeriesDetails[seriesId] = it }
    }

    override suspend fun savedSeriesDetails(seriesId: Long) = savedSeriesDetails[seriesId]

    override fun position(type: ContentType, contentId: Long) =
        positions.map { list -> list.firstOrNull { it.contentType == type && it.contentId == contentId } }

    override fun episodePositions(seriesId: Long): Flow<List<PlaybackPosition>> =
        positions.map { list ->
            val ids =
                episodes.value
                    .filter { it.seriesId == seriesId }
                    .map { it.id }
                    .toSet()
            list.filter { it.contentType == ContentType.SERIES && it.contentId in ids }
        }
}
