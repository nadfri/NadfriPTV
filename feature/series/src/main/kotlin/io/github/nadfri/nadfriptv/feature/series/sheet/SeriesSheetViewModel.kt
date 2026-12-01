package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository
import io.github.nadfri.nadfriptv.core.data.repository.TitleRepository
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.SeriesDetails
import io.github.nadfri.nadfriptv.core.player.external.InstalledPlayers
import io.github.nadfri.nadfriptv.core.ui.player.PlayerChoice
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPicker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
 * Fiche série (SPEC-UX screen 08): the series from the database at once; its sheet and episodes are
 * asked from the provider when it opens, and land in the database. Offline, the known episodes stay.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = SeriesSheetViewModel.Factory::class)
class SeriesSheetViewModel
    @AssistedInject
    constructor(
        @Assisted private val seriesId: Long,
        private val titles: TitleRepository,
        private val favorites: FavoritesRepository,
        player: PlayerRepository,
        newEpisodes: NewEpisodesRepository,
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

        /** What came out in this series, read in its playlist. */
        private val fresh: Flow<NewEpisodes?> =
            series
                .map { it?.playlistId }
                .distinctUntilChanged()
                .flatMapLatest { playlistId ->
                    if (playlistId == null) flowOf(null) else newEpisodes.newEpisodes(playlistId).map { it[seriesId] }
                }

        val uiState: StateFlow<SeriesSheetUiState> =
            combine(
                known,
                favorites.isFavorite(ContentType.SERIES, seriesId),
                chosenSeason,
                picker.state,
                fresh,
            ) { input, favorite, season, picking, new ->
                seriesSheetOf(input.copy(favorite = favorite, chosenSeason = season, newEpisodes = new))
                    .copy(player = picking)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SeriesSheetUiState())

        fun onOpenPlayers() = picker.open()

        fun onChoosePlayer(choice: PlayerChoice?) = picker.choose(choice)

        fun onDismissPlayers() = picker.close()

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
