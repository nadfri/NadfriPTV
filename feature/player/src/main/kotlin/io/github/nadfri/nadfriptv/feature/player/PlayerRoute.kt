package io.github.nadfri.nadfriptv.feature.player

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResult
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayers
import io.github.nadfri.nadfriptv.core.designsystem.R as DesignR

/** The player for [request]; [onExit] goes back to where it was opened from. */
@Composable
fun PlayerRoute(
    request: PlayRequest,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val languageTag = stringResource(DesignR.string.np_number_locale)
    val viewModel =
        hiltViewModel<PlayerViewModel, PlayerViewModel.Factory>(key = request.toString()) {
            it.create(request, languageTag)
        }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exit by rememberUpdatedState(onExit)
    LaunchedEffect(state.exit) { if (state.exit) exit() }
    BackHandler { viewModel.onEvent(PlayerEvent.Back) }
    KeepScreenOn()
    ExternalLauncher(state.externalLaunch, viewModel::onEvent)
    PlayerScreen(state, viewModel::onEvent, viewModel.surfacePlayer, modifier, languageTag)
}

/** Opens the external player asked by the view model and reports what it returns (SPEC-UX § 6). */
@Composable
private fun ExternalLauncher(launch: ExternalLaunch?, onEvent: (PlayerEvent) -> Unit) {
    var app by remember { mutableStateOf<ExternalPlayerApp?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val returned =
                app?.let { ExternalPlayers.result(it, result.resultCode, result.data) } ?: ExternalResult.Failed
            onEvent(PlayerEvent.ExternalReturned(returned))
        }
    LaunchedEffect(launch) {
        launch ?: return@LaunchedEffect
        app = launch.app
        val started =
            ExternalPlayers.intents(launch.app, launch.url, launch.title, launch.startMs).any { intent ->
                try {
                    launcher.launch(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    false
                }
            }
        onEvent(PlayerEvent.ExternalLaunched)
        if (!started) onEvent(PlayerEvent.ExternalReturned(ExternalResult.Failed))
    }
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
