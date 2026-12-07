package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking

/** Home of the active playlist; [onOpen] shows a movie or series sheet, [onPlay] starts playback. */
@Composable
fun HomeRoute(
    onOpen: (HomeTarget) -> Unit,
    onPlay: (target: HomeTarget, fromStart: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onSeeAll: (TitleRanking, ContentType) -> Unit = { _, _ -> },
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state,
        onUpdateNow = viewModel::onUpdateNow,
        onOpen = onOpen,
        onPlay = onPlay,
        modifier = modifier,
        onSeeAll = onSeeAll,
    )
}
