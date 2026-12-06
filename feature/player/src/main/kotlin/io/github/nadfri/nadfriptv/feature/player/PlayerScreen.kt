package io.github.nadfri.nadfriptv.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.playback.SeekScrub
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.feature.player.ui.ChannelPanel
import io.github.nadfri.nadfriptv.feature.player.ui.NextUpCard
import io.github.nadfri.nadfriptv.feature.player.ui.NpPlayerLoader
import io.github.nadfri.nadfriptv.feature.player.ui.PlayerChooser
import io.github.nadfri.nadfriptv.feature.player.ui.PlayerControls
import io.github.nadfri.nadfriptv.feature.player.ui.ProblemMessage
import io.github.nadfri.nadfriptv.feature.player.ui.ResumeWindow
import io.github.nadfri.nadfriptv.feature.player.ui.VideoFrame
import java.util.concurrent.TimeUnit

/**
 * Lecteur without state: the picture (09a), and over it at most one window — the controls (09),
 * with the settings bubble (10), the resume window (11) or the choice of player (12).
 */
@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onEvent: (PlayerEvent) -> Unit,
    player: Player?,
    modifier: Modifier = Modifier,
    languageTag: String = "fr",
) {
    val rootFocus = remember { FocusRequester() }
    val bare = state.overlay == PlayerOverlay.None && state.nextUp == null && state.problem == null
    LaunchedEffect(bare) { if (bare) rootFocus.requestFocus() }
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event -> PlayerKeys.handle(event, state, onEvent) }
            .focusRequester(rootFocus)
            .focusable(),
    ) {
        if (state.overlay != PlayerOverlay.Away) {
            VideoFrame(player, state.display.aspect, state.videoWidth, state.videoHeight)
        }
        if (bare) {
            state.seekHintForward?.let { forward ->
                val side = if (forward) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft
                SeekHint(forward, Modifier.align(side))
            }
        }
        Subtitles(state)
        Overlays(state, onEvent, languageTag)
    }
}

@Composable
private fun SeekHint(forward: Boolean, modifier: Modifier) {
    val label = if (forward) R.string.player_quick_seek_forward else R.string.player_quick_seek_back
    val edge = NpTheme.colors.background.copy(alpha = 0.94f)
    val clear = edge.copy(alpha = 0f)
    val veil = Brush.horizontalGradient(if (forward) listOf(clear, edge) else listOf(edge, clear))
    Box(
        modifier.fillMaxWidth(0.34f).fillMaxHeight().background(veil),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(label, TimeUnit.MILLISECONDS.toSeconds(SeekScrub.TAP_STEP_MS)),
            color = NpTheme.colors.textPrimary,
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}

@Composable
private fun Overlays(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit, languageTag: String) {
    PlaybackFeedback(state, onEvent)
    if (state.problem != null) return
    val overlay = state.overlay
    // One place for the controls, kept under the settings bubble: their focus survives it.
    if (overlay == PlayerOverlay.Controls || overlay is PlayerOverlay.Settings) {
        PlayerControls(state, onEvent, languageTag, openSection = (overlay as? PlayerOverlay.Settings)?.section)
    }
    when (overlay) {
        PlayerOverlay.None, PlayerOverlay.Controls -> state.nextUp?.let { NextUpCard(it, onEvent) }
        is PlayerOverlay.Channels -> ChannelPanel(overlay, onEvent)
        is PlayerOverlay.Settings -> Unit
        is PlayerOverlay.Resume -> ResumeWindow(state.title, overlay, onEvent)
        is PlayerOverlay.Chooser -> PlayerChooser(overlay, state.title, onEvent)
        PlayerOverlay.Away -> AwayMessage()
    }
}

@Composable
private fun PlaybackFeedback(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit) {
    val problem = state.problem
    when {
        problem != null -> ProblemMessage(problem, state.problemCode, onEvent)
        state.loading -> NpPlayerLoader(compact = false)
        state.buffering && state.overlay == PlayerOverlay.None -> NpPlayerLoader(compact = state.hasStarted)
    }
}

@Composable
private fun AwayMessage() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.player_away), style = MaterialTheme.typography.titleMedium)
    }
}

/** Subtitles drawn by the app, at the chosen size, raised above the controls when they show. */
@Composable
private fun Subtitles(state: PlayerUiState) {
    if (state.subtitleText.isBlank()) return
    val size =
        when (state.display.subtitleSize) {
            SubtitleSize.SMALL -> 16.sp
            SubtitleSize.MEDIUM -> 20.sp
            SubtitleSize.LARGE -> 26.sp
        }
    val bottom =
        if (state.overlay == PlayerOverlay.Controls ||
            state.overlay is PlayerOverlay.Settings
        ) {
            150.dp
        } else {
            NpDimens.SafeVertical * 2
        }
    Box(Modifier.fillMaxSize().padding(bottom = bottom, start = 96.dp, end = 96.dp), Alignment.BottomCenter) {
        Text(
            state.subtitleText,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = size, lineHeight = size * 1.25f),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
