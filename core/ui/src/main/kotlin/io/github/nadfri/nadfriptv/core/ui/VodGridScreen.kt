package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCategoryRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpFocusBackdrop
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.browse.BrowseCategory
import io.github.nadfri.nadfriptv.core.domain.browse.VodSelection
import io.github.nadfri.nadfriptv.core.model.VodSort

/**
 * Texts that differ between Films and Séries. [heading] is « Thriller · 412 films », null while
 * nothing is selected.
 */
@Immutable
data class VodGridTexts(val title: String, val heading: String?, val empty: String)

@Immutable
data class VodGridActions(
    val onSelectCategory: (String) -> Unit = {},
    val onSelectSort: (VodSort) -> Unit = {},
    val onOpen: (id: Long) -> Unit = {},
    /** « Rechercher » at the top of the categories; null shows no such row. */
    val onSearch: (() -> Unit)? = null,
    /** « Mettre à jour » above it, for the films or series alone; null shows no such row. */
    val onUpdate: (() -> Unit)? = null,
)

/**
 * Films or Séries (SPEC-UX screen 06), without state: categories on the left, the sort and a vertical
 * grid of posters on the right. Only the grid scrolls, downwards.
 */
@Composable
fun VodGridScreen(
    state: VodGridUiState,
    posters: LazyPagingItems<PosterItem>,
    texts: VodGridTexts,
    actions: VodGridActions,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberNpBackdropState()
    val focus = remember(backdrop) { GridFocus(backdrop) }
    Box(modifier.fillMaxSize()) {
        NpFocusBackdrop(focus.backdrop)
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = NpDimens.SpaceS, end = NpDimens.SpaceXl, top = NpDimens.SafeVertical),
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
        ) {
            val categories = Modifier.width(NpDimens.CategoryColumnWidth).fillMaxHeight()
            CategoryColumn(state, texts.title, actions, categories)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
                val showSort = state.selectedCategory.builtInLabel() == null
                Header(state, texts.heading, actions.onSelectSort, focus.sort.takeIf { showSort })
                // Only once the titles are read: while they load, « nothing here » would flash for a frame.
                val read = posters.loadState.refresh is LoadState.NotLoading
                if (!state.loading && read && posters.itemCount == 0) {
                    Text(texts.empty, style = MaterialTheme.typography.bodyLarge, color = NpTheme.colors.textTertiary)
                }
                // A new category or sort: its heading is up at once, the old posters stay until the new ones come.
                val stale = posters.loadState.refresh is LoadState.Loading && posters.itemCount > 0
                val veil = rememberPosterVeil(stale)
                Box {
                    PosterGrid(
                        posters,
                        state.marks(),
                        actions.onOpen,
                        focus,
                        state.selectedCategory to state.sort,
                        COLUMNS,
                        showSort,
                    )
                    PosterVeilOverlay(veil, Modifier.matchParentSize())
                }
            }
        }
    }
}

@Composable
private fun CategoryColumn(
    state: VodGridUiState,
    title: String,
    actions: VodGridActions,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = NpTheme.colors.textPrimary)
        LazyColumn(
            Modifier.npFocusRoom().focusRestorer(),
            contentPadding = npFocusRoomPadding(bottom = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        ) {
            actions.onUpdate?.let { update ->
                item(key = PAGE_UPDATE_ROW, contentType = PAGE_UPDATE_ROW) { PageUpdateRow(state.update, update) }
            }
            actions.onSearch?.let { search ->
                item(key = SEARCH_ROW, contentType = SEARCH_ROW) {
                    NpCategoryRow(
                        stringResource(R.string.vod_search),
                        selected = false,
                        onClick = search,
                        icon = NpIcons.Search,
                    )
                }
            }
            items(state.categories, key = { it.key }, contentType = { "category" }) { category ->
                NpCategoryRow(
                    category.key.builtInLabel() ?: category.name,
                    selected = category.key == state.selectedCategory,
                    onClick = { actions.onSelectCategory(category.key) },
                    icon = category.key.builtInIcon(),
                )
            }
        }
    }
}

@Composable
private fun Header(
    state: VodGridUiState,
    heading: String?,
    onSelectSort: (VodSort) -> Unit,
    sortFocus: FocusRequester?,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            heading.orEmpty(),
            style = MaterialTheme.typography.headlineMedium,
            color = NpTheme.colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (sortFocus != null) {
            val labels = VodSort.entries.map { stringResource(it.label()) }
            NpTabs(
                labels,
                selectedIndex = state.sort.ordinal,
                onSelect = { onSelectSort(VodSort.entries[it]) },
                selectedFocus = sortFocus,
            )
        }
    }
}

private fun VodSort.label() =
    when (this) {
        VodSort.NEWEST -> R.string.vod_sort_newest
        VodSort.TOP_RATED -> R.string.vod_sort_top_rated
        VodSort.ALPHABETICAL -> R.string.vod_sort_alphabetical
    }

private const val COLUMNS = 5

private const val SEARCH_ROW = "search"

@Composable
fun VodGridUiState.selectedCategoryLabel(): String? = selectedCategory.builtInLabel() ?: selectedName

/** Nouveautés, Favoris and Vus récemment wear an icon before their name, like Rechercher. */
private fun String?.builtInIcon() =
    when (this) {
        VodSelection.Newest.key -> NpIcons.Sparkle
        BrowseCategory.Favorites.key -> NpIcons.Heart
        BrowseCategory.Recent.key -> NpIcons.Clock
        else -> null
    }

@Composable
private fun String?.builtInLabel(): String? =
    when (this) {
        VodSelection.Newest.key -> stringResource(R.string.vod_category_newest)
        BrowseCategory.Favorites.key -> stringResource(R.string.vod_category_favorites)
        BrowseCategory.Recent.key -> stringResource(R.string.vod_category_recent)
        else -> null
    }
