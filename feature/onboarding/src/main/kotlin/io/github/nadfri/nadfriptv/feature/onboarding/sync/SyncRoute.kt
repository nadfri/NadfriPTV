package io.github.nadfri.nadfriptv.feature.onboarding.sync

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Synchronisation screen of [playlistId]; [onStartWatching] opens the app once live TV is ready. */
@Composable
fun SyncRoute(
    playlistId: Long,
    onStartWatching: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SyncViewModel =
        hiltViewModel<SyncViewModel, SyncViewModel.Factory>(key = "sync-$playlistId") { it.create(playlistId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SyncScreen(state, onStartWatching = onStartWatching, onRetry = viewModel::onRetry, modifier = modifier)
}
