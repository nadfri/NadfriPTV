package io.github.nadfri.nadfriptv.feature.onboarding.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.nadfri.nadfriptv.feature.onboarding.R

/** Connexion screen wired to its ViewModel; [onConnected] moves on to the first sync. */
@Composable
fun ConnectionRoute(
    onConnected: (playlistId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConnectionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultName = stringResource(R.string.connection_default_name)
    val picker = rememberPlaylistFilePicker(viewModel::onFilePicked)
    val actions =
        remember(viewModel, picker.pick, defaultName) {
            ConnectionActions(
                onKindChange = viewModel::onKindChange,
                onNameChange = viewModel::onNameChange,
                onServerChange = viewModel::onServerChange,
                onUsernameChange = viewModel::onUsernameChange,
                onPasswordChange = viewModel::onPasswordChange,
                onM3uUrlChange = viewModel::onM3uUrlChange,
                onPickFile = picker.pick,
                onConnect = { viewModel.onConnect(defaultName) },
            )
        }
    LaunchedEffect(state.connectedPlaylistId) {
        state.connectedPlaylistId?.let {
            viewModel.onConnectedHandled()
            onConnected(it)
        }
    }
    ConnectionScreen(state, actions, modifier, noFilePicker = picker.unavailable)
}
