package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButtonStyle
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIconButton
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpPill
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpClockFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.playback.PlayerTimings
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerUiState
import io.github.nadfri.nadfriptv.feature.player.R
import io.github.nadfri.nadfriptv.feature.player.SettingsSection

/**
 * Screen 09: what is playing at the top, the position and the buttons at the bottom (SPEC-UX § 5).
 * With [openSection], that setting's choices show in a bubble above its button; when it closes, the
 * focus goes back to the button.
 */
@Composable
internal fun PlayerControls(
    state: PlayerUiState,
    onEvent: (PlayerEvent) -> Unit,
    languageTag: String,
    modifier: Modifier = Modifier,
    openSection: SettingsSection? = null,
) {
    val playFocus = remember { FocusRequester() }
    val anchors = remember { SettingAnchors() }
    // Set when the focus left the controls: a focused button can vanish, « Épisode suivant » while
    // the next one loads, and nothing would take the remote any more until Back.
    var lost by remember { mutableIntStateOf(0) }
    val inside = remember { booleanArrayOf(false) }
    LaunchedEffect(lost) {
        // Moving between buttons passes through « no focus »: only a focus still gone a frame later is lost.
        if (lost > 0) withFrameNanos {}
        if (lost == 0 || !inside[0]) playFocus.requestFocus()
    }
    LaunchedEffect(openSection) { anchors.closed(openSection) }
    Box(
        modifier.fillMaxSize().onFocusChanged {
            if (inside[0] && !it.hasFocus) lost++
            inside[0] = it.hasFocus
        },
    ) {
        Heading(state, Modifier.align(Alignment.TopStart))
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Scrim)))
                .padding(horizontal = NpDimens.SafeHorizontal, vertical = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        ) {
            if (state.live) LiveActions(onEvent) else Progress(state, onEvent)
            Row(
                horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportButtons(state, onEvent, playFocus)
                Spacer(Modifier.weight(1f))
                SettingButtons(state, onEvent, languageTag, anchors)
            }
        }
        openSection?.let { SettingsBubble(state, it, { anchors.bounds[it] }, onEvent, languageTag) }
    }
}

private val Scrim = Color.Black.copy(alpha = 0.85f)

@Composable
private fun LiveActions(onEvent: (PlayerEvent) -> Unit) {
    val label = stringResource(R.string.player_channels)
    Row(
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NpPill(stringResource(R.string.player_live))
        NpIconButton(NpIcons.Live, label, onClick = { onEvent(PlayerEvent.OpenChannels) }, value = label)
    }
}

@Composable
private fun Heading(state: PlayerUiState, modifier: Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Scrim, Color.Transparent)))
            .padding(horizontal = NpDimens.SafeHorizontal, vertical = NpDimens.SafeVertical),
    ) {
        Text(
            state.title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        state.episode?.let {
            Text(episodeText(it), style = MaterialTheme.typography.bodyLarge, color = NpTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun Progress(
    state: PlayerUiState,
    onEvent: (PlayerEvent) -> Unit,
) {
    val clock = rememberNpClockFormat()
    Column(verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
        PlayerSeekBar(state.positionMs, state.durationMs, onSeek = { onEvent(PlayerEvent.SeekTo(it)) })
        Row(Modifier.fillMaxWidth()) {
            Text(clockText(state.positionMs), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            if (state.durationMs > 0) {
                val remaining = ((state.durationMs - state.positionMs) / state.speed).toLong().coerceAtLeast(0)
                val endsAt = clock.format(System.currentTimeMillis() + remaining)
                Text(
                    stringResource(R.string.player_ends_at, endsAt),
                    style = MaterialTheme.typography.labelLarge,
                    color = NpTheme.colors.textSecondary,
                )
                Spacer(Modifier.width(NpDimens.SpaceL))
                Text(clockText(state.durationMs), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TransportButtons(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit, playFocus: FocusRequester) {
    val previous = if (state.live) R.string.player_previous_channel else R.string.player_previous_episode
    val next = if (state.live) R.string.player_next_channel else R.string.player_next_episode
    if (state.hasPrevious) {
        NpIconButton(NpIcons.SkipPrevious, stringResource(previous), { onEvent(PlayerEvent.Skip(-1)) })
    }
    if (!state.live) {
        NpIconButton(
            NpIcons.Rewind,
            stringResource(R.string.player_back_30),
            { onEvent(PlayerEvent.SeekBy(-PlayerTimings.SEEK_STEP_MS)) },
            value = stringResource(R.string.player_seconds_30),
        )
    }
    NpIconButton(
        icon = if (state.playing) NpIcons.Pause else NpIcons.Play,
        contentDescription = stringResource(if (state.playing) R.string.player_pause else R.string.player_play),
        onClick = { onEvent(PlayerEvent.TogglePlay) },
        modifier = Modifier.focusRequester(playFocus),
        style = NpButtonStyle.Primary,
    )
    if (!state.live) {
        NpIconButton(
            NpIcons.Forward,
            stringResource(R.string.player_forward_30),
            { onEvent(PlayerEvent.SeekBy(PlayerTimings.SEEK_STEP_MS)) },
            value = stringResource(R.string.player_seconds_30),
        )
    }
    if (state.hasNext) {
        NpIconButton(NpIcons.SkipNext, stringResource(next), { onEvent(PlayerEvent.Skip(1)) })
    }
}

/** Audio before subtitles (SPEC-UX § 5); the format d'image shows its icon only. */
@Composable
private fun SettingButtons(
    state: PlayerUiState,
    onEvent: (PlayerEvent) -> Unit,
    languageTag: String,
    anchors: SettingAnchors,
) {
    fun open(section: SettingsSection) = onEvent(PlayerEvent.OpenSettings(section))
    TrackButtons(state, ::open, anchors)
    if (!state.live) {
        NpIconButton(
            NpIcons.Speed,
            stringResource(R.string.player_speed),
            { open(SettingsSection.SPEED) },
            Modifier.settingAnchor(anchors, SettingsSection.SPEED),
            value = stringResource(R.string.player_speed_value, speedText(state.speed, languageTag)),
        )
    }
    state.qualities.firstOrNull { it.selected }?.let {
        NpIconButton(
            NpIcons.Quality,
            stringResource(R.string.player_quality),
            { open(SettingsSection.QUALITY) },
            Modifier.settingAnchor(anchors, SettingsSection.QUALITY),
            value = qualityText(it),
        )
    }
    NpIconButton(
        NpIcons.Aspect,
        stringResource(R.string.player_aspect),
        { open(SettingsSection.ASPECT) },
        Modifier.settingAnchor(anchors, SettingsSection.ASPECT),
    )
    PlayerChoiceButton(onEvent)
}

@Composable
private fun TrackButtons(state: PlayerUiState, open: (SettingsSection) -> Unit, anchors: SettingAnchors) {
    if (state.audio.size > 1) {
        NpIconButton(
            NpIcons.Audio,
            stringResource(R.string.player_audio),
            { open(SettingsSection.AUDIO) },
            Modifier.settingAnchor(anchors, SettingsSection.AUDIO),
            value = audioValue(state.audio.firstOrNull { it.selected }),
        )
    }
    if (state.subtitles.isNotEmpty()) {
        val selected = state.subtitles.firstOrNull { it.selected && it.id != null }
        NpIconButton(
            NpIcons.Subtitles,
            stringResource(R.string.player_subtitles),
            { open(SettingsSection.SUBTITLES) },
            Modifier.settingAnchor(anchors, SettingsSection.SUBTITLES),
            value = selected?.let { audioValue(it.copy(channelCount = null)) },
        )
    }
}

/** Says which player plays (« ExoPlayer »), like the buttons before it say the language or the speed. */
@Composable
private fun PlayerChoiceButton(onEvent: (PlayerEvent) -> Unit) {
    NpIconButton(
        NpIcons.Play,
        stringResource(R.string.player_open_with),
        { onEvent(PlayerEvent.OpenChooser) },
        value = stringResource(R.string.player_chooser_builtin),
    )
}

/**
 * Where each settings button is, for the bubble to point at it, and its focus, to come back to it.
 * The bounds are read when the bubble is placed only: a button that moves re-places it, nothing recomposes.
 */
private class SettingAnchors {
    val bounds = mutableStateMapOf<SettingsSection, Rect>()
    private val focus = SettingsSection.entries.associateWith { FocusRequester() }
    private var lastOpen: SettingsSection? = null

    fun focusOf(section: SettingsSection): FocusRequester = focus.getValue(section)

    /** Called with the open section; when the bubble has just closed, its button gets the focus. */
    fun closed(open: SettingsSection?) {
        val previous = lastOpen
        lastOpen = open
        if (open == null && previous != null) runCatching { focus.getValue(previous).requestFocus() }
    }
}

/** Marks the button of [section]: where it is, and its focus. */
private fun Modifier.settingAnchor(anchors: SettingAnchors, section: SettingsSection): Modifier =
    focusRequester(anchors.focusOf(section)).onGloballyPositioned { anchors.bounds[section] = it.boundsInRoot() }
