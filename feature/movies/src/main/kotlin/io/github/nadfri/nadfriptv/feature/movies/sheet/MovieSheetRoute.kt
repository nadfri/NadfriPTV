package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Sheet of one movie; [onPlay] starts it (true from the beginning), [onPlayWith] lets the user choose
 * the player first, [onOpenMovie] opens a similar one.
 */
@Composable
fun MovieSheetRoute(
    movieId: Long,
    onPlay: (movieId: Long, fromStart: Boolean) -> Unit,
    onPlayWith: (movieId: Long) -> Unit,
    onOpenMovie: (id: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MovieSheetViewModel =
        hiltViewModel<MovieSheetViewModel, MovieSheetViewModel.Factory>(key = "movie-$movieId") { it.create(movieId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val actions =
        remember(viewModel, movieId, onPlay, onPlayWith, onOpenMovie, context) {
            MovieSheetActions(
                onPlay = { onPlay(movieId, it) },
                onToggleFavorite = viewModel::onToggleFavorite,
                onOpenMovie = onOpenMovie,
                onTrailer = { Trailer.open(context, it) },
                onPlayWith = { onPlayWith(movieId) },
            )
        }
    MovieSheetScreen(state, actions, modifier)
}
