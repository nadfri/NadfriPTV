package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRadioRow
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.playback.PlaybackSpeed
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerUiState
import io.github.nadfri.nadfriptv.feature.player.R
import io.github.nadfri.nadfriptv.feature.player.SettingsSection

/** The choices of one setting, shown in the bubble above its button (screen 10). */
@Composable
internal fun ColumnScope.SettingsChoices(
    state: PlayerUiState,
    section: SettingsSection,
    onEvent: (PlayerEvent) -> Unit,
    languageTag: String,
) {
    when (section) {
        SettingsSection.AUDIO -> AudioChoices(state, onEvent, languageTag)
        SettingsSection.SUBTITLES -> SubtitleChoices(state, onEvent, languageTag)
        SettingsSection.SPEED -> SpeedChoices(state, onEvent, languageTag)
        SettingsSection.QUALITY -> QualityChoices(state, onEvent)
        SettingsSection.ASPECT -> AspectChoices(state, onEvent)
    }
}

@Composable
private fun ColumnScope.AudioChoices(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit, languageTag: String) {
    Heading(R.string.player_audio)
    val focus = rememberFocus()
    state.audio.forEachIndexed { index, option ->
        NpRadioRow(
            label =
                listOfNotNull(
                    trackName(option, index, languageTag),
                    audioValue(option.copy(language = null)),
                ).joinToString(" · "),
            selected = option.selected,
            onSelect = { option.id?.let { onEvent(PlayerEvent.SelectAudio(it)) } },
            modifier = if (option.selected) Modifier.focusRequester(focus) else Modifier,
        )
    }
}

@Composable
private fun ColumnScope.SubtitleChoices(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit, languageTag: String) {
    Heading(R.string.player_subtitles)
    val focus = rememberFocus()
    state.subtitles.forEachIndexed { index, option ->
        NpRadioRow(
            label =
                if (option.id ==
                    null
                ) {
                    stringResource(R.string.player_subtitles_off)
                } else {
                    trackName(option, index, languageTag)
                },
            selected = option.selected,
            onSelect = { onEvent(PlayerEvent.SelectSubtitles(option.id)) },
            modifier = if (option.selected) Modifier.focusRequester(focus) else Modifier,
            description = if (option.id == null) stringResource(R.string.player_subtitles_off_hint) else null,
        )
    }
    Heading(R.string.player_subtitle_size)
    SubtitleSize.entries.forEach { size ->
        NpRadioRow(
            subtitleSizeText(size),
            state.display.subtitleSize == size,
            { onEvent(PlayerEvent.SelectSubtitleSize(size)) },
        )
    }
}

@Composable
private fun ColumnScope.SpeedChoices(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit, languageTag: String) {
    Heading(R.string.player_speed)
    val focus = rememberFocus()
    val kept = if (state.episode != null) R.string.player_speed_kept_series else R.string.player_speed_kept_movie
    PlaybackSpeed.choices.forEach { speed ->
        val selected = speed == state.speed
        NpRadioRow(
            label = stringResource(R.string.player_speed_value, speedText(speed, languageTag)),
            selected = selected,
            onSelect = { onEvent(PlayerEvent.SelectSpeed(speed)) },
            modifier = if (selected) Modifier.focusRequester(focus) else Modifier,
            description = if (selected && speed != PlaybackSpeed.NORMAL) stringResource(kept) else null,
        )
    }
}

@Composable
private fun ColumnScope.QualityChoices(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit) {
    Heading(R.string.player_quality)
    val focus = rememberFocus()
    state.qualities.forEach { option ->
        NpRadioRow(
            label = qualityText(option),
            selected = option.selected,
            onSelect = { onEvent(PlayerEvent.SelectQuality(option.key)) },
            modifier = if (option.selected) Modifier.focusRequester(focus) else Modifier,
        )
    }
}

@Composable
private fun ColumnScope.AspectChoices(state: PlayerUiState, onEvent: (PlayerEvent) -> Unit) {
    Heading(R.string.player_aspect)
    val focus = rememberFocus()
    AspectFormat.entries.forEach { aspect ->
        val selected = state.display.aspect == aspect
        NpRadioRow(
            label = aspectText(aspect),
            selected = selected,
            onSelect = { onEvent(PlayerEvent.SelectAspect(aspect)) },
            modifier = if (selected) Modifier.focusRequester(focus) else Modifier,
        )
    }
}

@Composable
private fun Heading(label: Int) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.labelLarge,
        color = NpTheme.colors.textSecondary,
        modifier = Modifier.padding(top = NpDimens.SpaceM),
    )
}

/** A focus requester given focus as soon as its element is shown. */
@Composable
private fun rememberFocus(): FocusRequester {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    return focus
}
