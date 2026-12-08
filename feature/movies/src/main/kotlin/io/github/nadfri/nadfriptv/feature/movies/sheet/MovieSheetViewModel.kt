package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.data.repository.TitleRepository
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.player.external.InstalledPlayers
import io.github.nadfri.nadfriptv.core.ui.player.PlayerChoice
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPicker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Fiche film (SPEC-UX screen 07): the movie from the database at once, with the provider's sheet
 * (summary, cast, backdrop) kept from the last opening, then the provider's fresh one when it answers.
 * Without network the sheet keeps what it knows, short but usable.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = MovieSheetViewModel.Factory::class)
class MovieSheetViewModel
    @AssistedInject
    constructor(
        @Assisted private val movieId: Long,
        private val titles: TitleRepository,
        private val favorites: FavoritesRepository,
        player: PlayerRepository,
        players: InstalledPlayers,
        dispatchers: AppDispatchers,
    ) : ViewModel() {
        private val picker =
            PlayerPicker(
                viewModelScope,
                dispatchers.io,
                player.preferences,
                { players.list().map { PlayerChoice(it.packageName, it.label) } },
                player::setDefaultPlayer,
            )

        private val movie: Flow<Movie?> =
            titles.movie(movieId).shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 1)

        /**
         * The sheet kept from the last opening first, so its backdrop shows at once, then the provider's,
         * asked once per movie. Null when there is neither, and the kept one stays when the provider
         * cannot be reached.
         */
        private val details: Flow<Refresh> =
            movie.distinctUntilChangedBy { it?.id }.flatMapLatest { movie ->
                if (movie == null) {
                    flowOf(Refresh(loading = false, details = null))
                } else {
                    flow {
                        val saved = titles.savedMovieDetails(movie.id)
                        emit(Refresh(loading = true, details = saved))
                        emit(Refresh(loading = false, details = loadDetails(movie) ?: saved))
                    }
                }
            }

        private val similar: Flow<List<Movie>> =
            movie.distinctUntilChangedBy { it?.id }.flatMapLatest { movie ->
                if (movie == null) flowOf(emptyList()) else titles.similarMovies(movie, SIMILAR_COUNT)
            }

        val uiState: StateFlow<MovieSheetUiState> =
            combine(
                movie,
                details,
                titles.position(ContentType.MOVIE, movieId),
                favorites.isFavorite(ContentType.MOVIE, movieId),
                similar,
            ) { movie, refresh, position, favorite, similar ->
                movieSheetOf(movie, refresh.details, refresh.loading, position, favorite, similar)
            }.combine(
                picker.state,
            ) { sheet, picking ->
                sheet.copy(
                    player = picking,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MovieSheetUiState())

        fun onOpenPlayers() = picker.open()

        fun onChoosePlayer(choice: PlayerChoice?) = picker.choose(choice)

        fun onDismissPlayers() = picker.close()

        fun onToggleFavorite() {
            viewModelScope.launch {
                val movie = movie.first() ?: return@launch
                favorites.setFavorite(movie.playlistId, ContentType.MOVIE, movieId, !uiState.value.favorite)
            }
        }

        /** The provider's sheet, and whether it is still being asked for. */
        private data class Refresh(val loading: Boolean, val details: MovieDetails?)

        private suspend fun loadDetails(movie: Movie): MovieDetails? =
            try {
                titles.movieDetails(movie)
            } catch (_: IOException) {
                // Offline or provider error: the sheet keeps what the catalogue knows.
                null
            }

        @AssistedFactory
        interface Factory {
            fun create(movieId: Long): MovieSheetViewModel
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val SIMILAR_COUNT = SIMILAR_COLUMNS
        }
    }
