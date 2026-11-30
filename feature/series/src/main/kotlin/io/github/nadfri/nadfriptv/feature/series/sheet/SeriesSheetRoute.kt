package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Sheet of one series; [onPlay] starts an episode (true from the beginning). */
@Composable
fun SeriesSheetRoute(
    seriesId: Long,
    onPlay: (episodeId: Long, fromStart: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeriesSheetViewModel =
        hiltViewModel<SeriesSheetViewModel, SeriesSheetViewModel.Factory>(key = "series-$seriesId") {
            it.create(seriesId)
        },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onPlay) {
            SeriesSheetActions(onPlay, viewModel::onSelectSeason, viewModel::onToggleFavorite)
        }
    SeriesSheetScreen(state, actions, modifier)
}
