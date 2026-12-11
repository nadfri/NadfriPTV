package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.ui.Trailer
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerActions

/** Sheet of one series; [onPlay] starts an episode from where [PlayStart] says. */
@Composable
fun SeriesSheetRoute(
    seriesId: Long,
    onPlay: (episodeId: Long, start: PlayStart) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeriesSheetViewModel =
        hiltViewModel<SeriesSheetViewModel, SeriesSheetViewModel.Factory>(key = "series-$seriesId") {
            it.create(seriesId)
        },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val actions =
        remember(viewModel, onPlay, context) {
            SeriesSheetActions(
                onPlay,
                viewModel::onSelectSeason,
                viewModel::onToggleFavorite,
                onTrailer = { Trailer.open(context, it) },
                player =
                    PlayerPickerActions(
                        viewModel::onOpenPlayers,
                        viewModel::onChoosePlayer,
                        viewModel::onDismissPlayers,
                    ),
            )
        }
    SeriesSheetScreen(state, actions, modifier)
}
