package io.github.nadfri.nadfriptv.feature.epg

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** TV guide of the active playlist; [onPlay] opens the player on a channel. */
@Composable
fun GuideRoute(
    onPlay: (channelId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GuideViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onPlay) {
            GuideActions(
                onSelectCategory = viewModel::onSelectCategory,
                onFocusProgram = viewModel::onFocusProgram,
                onShift = viewModel::onShift,
                onSelectDay = viewModel::onSelectDay,
                onPlay = onPlay,
            )
        }
    GuideScreen(state, actions, modifier)
}
