package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Live TV of the active playlist; [onPlay] activates the chosen channel. */
@Composable
fun LiveRoute(
    onPlay: (channelId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LiveViewModel = hiltViewModel(),
    video: LiveVideoPreview? = null,
    onLeaveCategory: () -> Unit = {},
    /** « Rechercher » at the top of the categories: the search, on the channels. */
    onSearch: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LiveScreen(
        state,
        onSelectCategory = {
            if (it != state.selectedCategory) onLeaveCategory()
            viewModel.onSelectCategory(it)
        },
        onFocusChannel = viewModel::onFocusChannel,
        onPlay = onPlay,
        modifier = modifier,
        onToggleFavorite = viewModel::onToggleFavorite,
        video = video,
        onSearch = onSearch,
        onUpdate = viewModel::onUpdate,
    )
}
