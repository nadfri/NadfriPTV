package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpEpisodeRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpEpisodeThumb
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.ui.durationText
import io.github.nadfri.nadfriptv.feature.series.R

/** The episodes of the selected season; OK plays one, resuming it when the user stopped in it. */
@Composable
internal fun Episodes(
    state: SeriesSheetUiState,
    onPlay: (episodeId: Long, start: PlayStart) -> Unit,
    modifier: Modifier = Modifier,
) {
    val message =
        when {
            state.episodesLoading -> R.string.series_sheet_episodes_loading
            state.episodes.isEmpty() -> R.string.series_sheet_no_episodes
            else -> null
        }
    if (message != null) {
        Text(stringResource(message), style = MaterialTheme.typography.bodyLarge, color = NpTheme.colors.textTertiary)
        return
    }
    val numbers = rememberNpNumberFormat()
    val current = state.play?.episodeId
    LazyColumn(
        modifier.fillMaxHeight().npFocusRoom(),
        contentPadding = npFocusRoomPadding(bottom = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
    ) {
        items(state.episodes, key = { it.id }, contentType = { "episode" }) { episode ->
            NpEpisodeRow(
                title = episode.title,
                onClick = { onPlay(episode.id, PlayStart.ASK) },
                thumb = NpEpisodeThumb(numbers.format(episode.number), episode.imageUrl, episode.id == current),
                meta = episodeMeta(episode),
                plot = episode.plot,
                progress = episode.progress,
                watched = episode.watched,
            )
        }
    }
}

/** « 50 min », « 50 min · il reste 12 min » or « 50 min · Vu ». */
@Composable
private fun episodeMeta(episode: EpisodeItem): String? {
    val parts =
        listOfNotNull(
            episode.durationMs?.let { durationText(it) },
            episode.remainingMs?.let { stringResource(R.string.series_sheet_remaining, durationText(it)) },
            stringResource(R.string.series_sheet_watched).takeIf { episode.watched },
        )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
