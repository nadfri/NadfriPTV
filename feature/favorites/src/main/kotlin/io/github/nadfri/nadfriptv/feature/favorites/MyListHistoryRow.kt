package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.component.NpEpisodeRow
import io.github.nadfri.nadfriptv.core.ui.clockText

/** One line of the history: the title, what was played and where the user stands in it. */
@Composable
internal fun HistoryRow(
    item: HistoryItem,
    onClick: () -> Unit,
) {
    val kind =
        item.episode?.let { (season, number) -> stringResource(R.string.my_list_episode, season, number) }
            ?: stringResource(R.string.my_list_kind_movie)
    val state =
        when {
            item.watched -> stringResource(R.string.my_list_watched)
            item.resumeAtMs != null -> stringResource(R.string.my_list_stopped_at, clockText(item.resumeAtMs))
            else -> null
        }
    NpEpisodeRow(
        number = null,
        title = item.title,
        onClick = onClick,
        meta = listOfNotNull(kind, state).joinToString(" · "),
        progress = item.progress,
        watched = item.watched,
    )
}
