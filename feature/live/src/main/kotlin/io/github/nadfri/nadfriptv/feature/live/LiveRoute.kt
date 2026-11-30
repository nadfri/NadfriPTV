package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Live TV of the active playlist; [onPlay] opens the player on a channel. */
@Composable
fun LiveRoute(
    onPlay: (channelId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LiveViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LiveScreen(
        state,
        onSelectCategory = viewModel::onSelectCategory,
        onFocusChannel = viewModel::onFocusChannel,
        onPlay = onPlay,
        modifier = modifier,
        onToggleFavorite = viewModel::onToggleFavorite,
    )
}
