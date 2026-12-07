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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    PlayerContent(viewModel, onExit, modifier, languageTag)
}

@Composable
fun rememberGalleryPlayer(owner: ViewModelStoreOwner): PlayerViewModel {
    val languageTag = stringResource(DesignR.string.np_number_locale)
    return hiltViewModel<PlayerViewModel, PlayerViewModel.Factory>(viewModelStoreOwner = owner, key = "live-gallery") {
        it.create(null, languageTag)
    }
}

/** The gallery's stream full screen: the same stream here, or the player the user always uses. */
@Composable
fun GalleryPlayerRoute(viewModel: PlayerViewModel, channelId: Long, onExit: () -> Unit) {
    val languageTag = stringResource(DesignR.string.np_number_locale)
    LaunchedEffect(viewModel, channelId) {
        if (viewModel.uiState.value.channelId == null) viewModel.onEvent(PlayerEvent.StartPreview(channelId))
        viewModel.onEvent(PlayerEvent.Expand)
    }
    PlayerContent(
        viewModel,
        onExit = {
            viewModel.onEvent(PlayerEvent.PreviewRestored)
            onExit()
        },
        modifier = Modifier,
        languageTag = languageTag,
    )
}

@Composable
private fun PlayerContent(
    viewModel: PlayerViewModel,
    onExit: () -> Unit,
    modifier: Modifier,
    languageTag: String,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exit by rememberUpdatedState(onExit)
    LaunchedEffect(state.exit) { if (state.exit) exit() }
    BackHandler { viewModel.onEvent(PlayerEvent.Back) }
    KeepScreenOn()
    ExternalLauncher(state.externalLaunch, viewModel::onEvent)
    PlayerScreen(state, viewModel::onEvent, viewModel.surfacePlayer, modifier, languageTag)
}

/**
 * Opens the external player asked by the view model and reports what it returns (SPEC-UX § 6).
 * A player that hands no result back (VLC) is opened on its own; coming back to NadfriPTV is its return.
 */
@Composable
private fun ExternalLauncher(launch: ExternalLaunch?, onEvent: (PlayerEvent) -> Unit) {
    var app by remember { mutableStateOf<ExternalPlayerApp?>(null) }
    var awayWithoutResult by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val returned =
                app?.let { ExternalPlayers.result(it, result.resultCode, result.data) } ?: ExternalResult.Failed
            onEvent(PlayerEvent.ExternalReturned(returned))
        }
    ReturnFromPlayer(awayWithoutResult) {
        awayWithoutResult = false
        onEvent(PlayerEvent.ExternalReturned(ExternalResult.Unreported))
    }
    LaunchedEffect(launch) {
        launch ?: return@LaunchedEffect
        app = launch.app
        val withResult = ExternalPlayers.handsBackResult(launch.app)
        val started =
            ExternalPlayers.intents(launch.app, launch.url, launch.title, launch.startMs).any { intent ->
                try {
                    if (withResult) launcher.launch(intent) else context.startActivity(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    false
                }
            }
        onEvent(PlayerEvent.ExternalLaunched)
        if (!started) onEvent(PlayerEvent.ExternalReturned(ExternalResult.Failed))
        awayWithoutResult = started && !withResult
    }
}

/** Calls [onBack] when the screen is shown again after it was hidden by the other player. */
@Composable
private fun ReturnFromPlayer(away: Boolean, onBack: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val back by rememberUpdatedState(onBack)
    DisposableEffect(owner, away) {
        var hidden = false
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_STOP -> hidden = true
                    Lifecycle.Event.ON_START -> if (away && hidden) back()
                    else -> Unit
                }
            }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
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
