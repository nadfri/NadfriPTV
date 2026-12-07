package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpCardTextsHeight
import io.github.nadfri.nadfriptv.core.designsystem.focus.NpNoFocusScroll
import io.github.nadfri.nadfriptv.core.designsystem.focus.NpWholeItems
import io.github.nadfri.nadfriptv.core.designsystem.focus.npWholeItem
import io.github.nadfri.nadfriptv.core.designsystem.focus.rememberNpWholeItems
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpLineHeight
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.LocalNpPosterHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.ui.WholeRows
import io.github.nadfri.nadfriptv.core.ui.newEpisodesText

@Immutable
data class MyListActions(
    val onSelectFilter: (MyListFilter) -> Unit = {},
    val onOpen: (MyListTarget) -> Unit = {},
)

/**
 * Favoris (SPEC-UX screen 14), without state: the filter tabs, then the favourites and the history
 * as posters, all in one vertical grid (nothing scrolls sideways).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyListScreen(
    state: MyListUiState,
    actions: MyListActions,
    modifier: Modifier = Modifier,
) {
    val filterFocus = remember { FocusRequester() }
    Column(
        modifier
            .fillMaxSize()
            .padding(start = NpDimens.SpaceXl, end = NpDimens.SpaceXl, top = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
    ) {
        Header(state, actions.onSelectFilter, filterFocus)
        val grid = rememberLazyGridState()
        val whole = rememberNpWholeItems(grid)
        BoxWithConstraints(Modifier.weight(1f)) {
            CompositionLocalProvider(
                LocalNpPosterHeight provides rememberMyListPosterHeight(constraints),
                // Focus scrolls the grid by whole rows (npWholeItem), never to the middle of one.
                LocalBringIntoViewSpec provides NpNoFocusScroll,
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(COLUMNS),
                    state = grid,
                    modifier = Modifier.fillMaxSize().focusRestorer(),
                    contentPadding = PaddingValues(top = NpDimens.FocusRoom, bottom = NpDimens.SafeVertical),
                    verticalArrangement = Arrangement.spacedBy(RowSpacing),
                    horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
                ) {
                    val items = WholeGridItems(this, whole)
                    items.favorites(state, actions.onOpen)
                    if (state.filter != MyListFilter.NEW_EPISODES) items.history(state, actions.onOpen)
                }
            }
        }
    }
    LaunchedEffect(state.loading) { if (!state.loading) filterFocus.requestFocus() }
}

/**
 * Posters just small enough for a section title and two rows of cards to fit under the tabs whole;
 * full size when they fit already.
 */
@Composable
private fun rememberMyListPosterHeight(constraints: Constraints): Dp {
    val density = LocalDensity.current
    val texts = rememberNpCardTextsHeight()
    val title = rememberNpLineHeight(MaterialTheme.typography.headlineSmall)
    return remember(constraints.maxHeight, texts, title, density) {
        with(density) {
            val spacing = RowSpacing.roundToPx()
            val available =
                if (constraints.hasBoundedHeight) {
                    val paddings = (NpDimens.FocusRoom + NpDimens.SafeVertical).roundToPx()
                    constraints.maxHeight - paddings - title - spacing
                } else {
                    Int.MAX_VALUE / 2
                }
            WholeRows.fit(available, texts, spacing, NpDimens.PosterHeight.roundToPx()).posterPx.toDp()
        }
    }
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

private fun WholeGridItems.favorites(
    state: MyListUiState,
    onOpen: (MyListTarget) -> Unit,
) {
    val news = state.filter == MyListFilter.NEW_EPISODES
    val title = if (news) R.string.my_list_new_episodes else R.string.my_list_favorites
    fullLine("favorites-title") { SectionTitle(stringResource(title), state.favorites.size) }
    if (state.favorites.isEmpty() && !state.loading) {
        fullLine("favorites-empty") { Hint(stringResource(R.string.my_list_favorites_empty)) }
    }
    cards(state.favorites, key = { "fav-${it.target}" }, contentType = "favorite") { item, modifier ->
        val ratings = rememberNpRatingFormat()
        NpCard(
            title = item.title,
            onClick = { onOpen(item.target) },
            modifier = modifier,
            subtitle =
                item.next?.let { (season, number) -> stringResource(R.string.my_list_episode, season, number) }
                    ?: stringResource(kindOf(item.target)),
            newEpisodes = newEpisodesText(item.newEpisodes),
            rating = item.rating?.takeIf { it > 0f }?.let(ratings::format),
            poster = { NpRemoteImage(item.imageUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
        )
    }
}

private fun WholeGridItems.history(
    state: MyListUiState,
    onOpen: (MyListTarget) -> Unit,
) {
    fullLine("history-title") { SectionTitle(stringResource(R.string.my_list_history), null) }
    if (state.history.isEmpty() && !state.loading) {
        fullLine("history-empty") { Hint(stringResource(R.string.my_list_history_empty)) }
    }
    cards(state.history, key = { "history-${it.target}" }, contentType = "history") { item, modifier ->
        HistoryCard(item, onClick = { onOpen(item.target) }, modifier = modifier)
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

/**
 * Adds the items of the grid in order, each one seen only whole (see `npWholeItem`): the first row
 * of a section is shown with the title above it.
 */
private class WholeGridItems(
    private val scope: LazyGridScope,
    private val whole: NpWholeItems,
) {
    private var count = 0
    private var title = 0

    fun fullLine(
        key: String,
        content: @Composable () -> Unit,
    ) {
        val index = count++
        if (key.endsWith("-title")) title = index
        scope.item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) {
            Box(Modifier.npWholeItem(whole, index)) { content() }
        }
    }

    fun <T> cards(
        items: List<T>,
        key: (T) -> Any,
        contentType: String,
        card: @Composable (T, Modifier) -> Unit,
    ) {
        val first = count
        val sectionTitle = title
        count += items.size
        scope.items(items.size, key = { key(items[it]) }, contentType = { contentType }) { position ->
            val index = first + position
            val top = if (position < COLUMNS) sectionTitle else index
            card(items[position], Modifier.npWholeItem(whole, index, top))
        }
    }
}

internal fun kindOf(target: MyListTarget): Int =
    when (target) {
        is MyListTarget.Movie -> R.string.my_list_kind_movie
        is MyListTarget.Series -> R.string.my_list_kind_series
        is MyListTarget.Channel -> R.string.my_list_kind_channel
    }

/** Five posters a row beside the rail. */
private const val COLUMNS = 5

private val RowSpacing = NpDimens.SpaceL
