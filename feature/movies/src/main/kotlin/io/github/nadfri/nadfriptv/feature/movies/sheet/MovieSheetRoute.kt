package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Sheet of one movie; [onPlay] starts it (true from the beginning), [onOpenMovie] opens a similar one. */
@Composable
fun MovieSheetRoute(
    movieId: Long,
    onPlay: (movieId: Long, fromStart: Boolean) -> Unit,
    onOpenMovie: (id: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MovieSheetViewModel =
        hiltViewModel<MovieSheetViewModel, MovieSheetViewModel.Factory>(key = "movie-$movieId") { it.create(movieId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, movieId, onPlay, onOpenMovie) {
            MovieSheetActions({ onPlay(movieId, it) }, viewModel::onToggleFavorite, onOpenMovie)
        }
    MovieSheetScreen(state, actions, modifier)
}
