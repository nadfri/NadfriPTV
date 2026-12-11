package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.ui.clockText
import io.github.nadfri.nadfriptv.core.ui.durationText
import io.github.nadfri.nadfriptv.core.ui.rememberCardMarks

/**
 * One title of the history, a poster like the favourites above it: the episode in a pill top left
 * (« S1 · É4 »), where the user stands under the title, the progress at the bottom of the poster.
 */
@Composable
internal fun HistoryCard(
    item: HistoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val episode =
        item.episode?.let { (season, number) -> stringResource(R.string.my_list_episode_badge, season, number) }
    val marks = rememberCardMarks(item.rating, item.marks)
    NpCard(
        title = item.title,
        onClick = onClick,
        modifier = modifier,
        subtitle = historyState(item),
        badge = episode,
        progress = item.progress,
        rating = marks.rating,
        qualities = marks.qualities,
        tags = marks.tags,
        poster = { NpRemoteImage(item.imageUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
    )
}

@Composable
private fun historyState(item: HistoryItem): String =
    when {
        item.watched -> stringResource(R.string.my_list_watched)
        item.remainingMs != null -> stringResource(R.string.my_list_time_left, durationText(item.remainingMs))
        item.resumeAtMs != null -> stringResource(R.string.my_list_stopped_at, clockText(item.resumeAtMs))
        item.episode != null -> stringResource(R.string.my_list_kind_series)
        else -> stringResource(R.string.my_list_kind_movie)
    }
