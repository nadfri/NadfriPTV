package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.ui.newEpisodesText

@Immutable
data class MyListActions(
    val onSelectFilter: (MyListFilter) -> Unit = {},
    val onOpen: (MyListTarget) -> Unit = {},
)

/**
 * Favoris (SPEC-UX screen 14), without state: the filter tabs, the favourites as posters, then
 * the history, all in one vertical grid (nothing scrolls sideways).
 */
@Composable
fun MyListScreen(
    state: MyListUiState,
    actions: MyListActions,
    modifier: Modifier = Modifier,
) {
    val filterFocus = remember { FocusRequester() }
    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        modifier = modifier.fillMaxSize().focusRestorer(),
        contentPadding = PaddingValues(horizontal = NpDimens.SpaceXl, vertical = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
    ) {
        fullLine("header") { Header(state, actions.onSelectFilter, filterFocus) }
        favorites(state, actions.onOpen)
        if (state.filter != MyListFilter.NEW_EPISODES) history(state, actions.onOpen)
    }
    LaunchedEffect(state.loading) { if (!state.loading) filterFocus.requestFocus() }
}

@Composable
private fun Header(
    state: MyListUiState,
    onSelect: (MyListFilter) -> Unit,
    focus: FocusRequester,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.my_list_title),
            style = MaterialTheme.typography.headlineLarge,
            color = NpTheme.colors.textPrimary,
        )
        val filters = MyListFilter.entries.filter { it != MyListFilter.NEW_EPISODES || state.newEpisodesCount > 0 }
        val numbers = rememberNpNumberFormat()
        val labels = filters.map { filterLabel(it, numbers.format(state.newEpisodesCount)) }
        NpTabs(labels, filters.indexOf(state.filter), { onSelect(filters[it]) }, selectedFocus = focus)
    }
}

@Composable
private fun filterLabel(
    filter: MyListFilter,
    count: String,
): String =
    when (filter) {
        MyListFilter.ALL -> stringResource(R.string.my_list_filter_all)
        MyListFilter.NEW_EPISODES -> stringResource(R.string.my_list_filter_new_episodes, count)
        MyListFilter.CHANNELS -> stringResource(R.string.my_list_filter_channels)
        MyListFilter.MOVIES -> stringResource(R.string.my_list_filter_movies)
        MyListFilter.SERIES -> stringResource(R.string.my_list_filter_series)
    }

private fun LazyGridScope.favorites(
    state: MyListUiState,
    onOpen: (MyListTarget) -> Unit,
) {
    val news = state.filter == MyListFilter.NEW_EPISODES
    val title = if (news) R.string.my_list_new_episodes else R.string.my_list_favorites
    fullLine("favorites-title") { SectionTitle(stringResource(title), state.favorites.size) }
    if (state.favorites.isEmpty() && !state.loading) {
        fullLine("favorites-empty") { Hint(stringResource(R.string.my_list_favorites_empty)) }
    }
    items(state.favorites, key = { "fav-${it.target}" }, contentType = { "favorite" }) { item ->
        val ratings = rememberNpRatingFormat()
        NpCard(
            title = item.title,
            onClick = { onOpen(item.target) },
            subtitle =
                item.next?.let { (season, number) -> stringResource(R.string.my_list_episode, season, number) }
                    ?: stringResource(kindOf(item.target)),
            newEpisodes = newEpisodesText(item.newEpisodes),
            rating = item.rating?.takeIf { it > 0f }?.let(ratings::format),
            poster = { NpRemoteImage(item.imageUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
        )
    }
}

private fun LazyGridScope.history(
    state: MyListUiState,
    onOpen: (MyListTarget) -> Unit,
) {
    fullLine("history-title") { SectionTitle(stringResource(R.string.my_list_history), null) }
    if (state.history.isEmpty() && !state.loading) {
        fullLine("history-empty") { Hint(stringResource(R.string.my_list_history_empty)) }
    }
    items(
        state.history,
        key = { "history-${it.target}" },
        span = { GridItemSpan(maxLineSpan) },
        contentType = { "history" },
    ) { item ->
        HistoryRow(item, onClick = { onOpen(item.target) })
    }
}

@Composable
private fun SectionTitle(
    title: String,
    count: Int?,
) {
    val numbers = rememberNpNumberFormat()
    Row(horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceS)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = NpTheme.colors.textPrimary)
        if (count != null && count > 0) {
            Text(
                "· ${numbers.format(count)}",
                style = MaterialTheme.typography.headlineSmall,
                color = NpTheme.colors.textTertiary,
            )
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = NpTheme.colors.textTertiary)
}

private fun LazyGridScope.fullLine(
    key: String,
    content: @Composable () -> Unit,
) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

internal fun kindOf(target: MyListTarget): Int =
    when (target) {
        is MyListTarget.Movie -> R.string.my_list_kind_movie
        is MyListTarget.Series -> R.string.my_list_kind_series
        is MyListTarget.Channel -> R.string.my_list_kind_channel
    }

/** Six posters of 120 dp fit the width beside the rail. */
private const val COLUMNS = 5
