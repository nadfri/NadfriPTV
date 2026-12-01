package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.data.repository.TitleRepository
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.SeriesDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Fiche série (SPEC-UX screen 08): the series from the database at once; its sheet and episodes are
 * asked from the provider when it opens, and land in the database. Offline, the known episodes stay.
 */
@HiltViewModel(assistedFactory = SeriesSheetViewModel.Factory::class)
class SeriesSheetViewModel
    @AssistedInject
    constructor(
        @Assisted private val seriesId: Long,
        private val titles: TitleRepository,
        private val favorites: FavoritesRepository,
        player: PlayerRepository,
    ) : ViewModel() {
        private val chosenSeason = MutableStateFlow<Int?>(null)

        private val series: Flow<Series?> =
            titles.series(seriesId).shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 1)

        /**
         * The provider's answer, asked once per sheet: refreshing first, with the sheet kept from the last
         * opening so its backdrop shows at once, then the provider's (the kept one when it has none or is
         * unreachable).
         */
        private val refresh: Flow<Refresh> =
            flow {
                val saved = titles.savedSeriesDetails(seriesId)
                emit(Refresh(refreshing = true, details = saved))
                emit(Refresh(refreshing = false, details = loadDetails() ?: saved))
            }.shareIn(viewModelScope, SharingStarted.Lazily, 1)

        private val known =
            combine(series, refresh, titles.episodes(seriesId), titles.episodePositions(seriesId)) {
                series,
                refresh,
                episodes,
                positions,
                ->
                SeriesSheetInput(series, refresh.details, refresh.refreshing, episodes, positions, false, null)
            }

        val uiState: StateFlow<SeriesSheetUiState> =
            combine(
                known,
                favorites.isFavorite(ContentType.SERIES, seriesId),
                chosenSeason,
                player.preferences.map { it.defaultPlayerLabel },
            ) { input, favorite, season, playerName ->
                seriesSheetOf(input.copy(favorite = favorite, chosenSeason = season)).copy(playerName = playerName)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SeriesSheetUiState())

        fun onSelectSeason(season: Int) {
            chosenSeason.value = season
        }

        fun onToggleFavorite() {
            viewModelScope.launch {
                val series = series.first() ?: return@launch
                favorites.setFavorite(series.playlistId, ContentType.SERIES, seriesId, !uiState.value.favorite)
            }
        }

        private suspend fun loadDetails(): SeriesDetails? =
            try {
                titles.refreshSeries(seriesId)
            } catch (_: IOException) {
                // Offline or provider error: the sheet keeps the episodes already known.
                null
            }

        private data class Refresh(val refreshing: Boolean, val details: SeriesDetails?)

        @AssistedFactory
        interface Factory {
            fun create(seriesId: Long): SeriesSheetViewModel
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
