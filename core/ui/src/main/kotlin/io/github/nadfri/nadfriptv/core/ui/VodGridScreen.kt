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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCategoryRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpFocusBackdrop
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMark
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.component.npBackdropSource
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.browse.MergedCategory
import io.github.nadfri.nadfriptv.core.domain.browse.VodSelection
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.Quality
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
                .padding(start = NpDimens.SpaceXl, end = NpDimens.SpaceXl, top = NpDimens.SafeVertical),
            horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
        ) {
            CategoryColumn(state, texts.title, actions.onSelectCategory, Modifier.width(CategoryWidth).fillMaxHeight())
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
    onSelect: (String) -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = NpTheme.colors.textPrimary)
        LazyColumn(
            Modifier.npFocusRoom().focusRestorer(),
            contentPadding = npFocusRoomPadding(bottom = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        ) {
            items(state.categories, key = { it.key }, contentType = { "category" }) { category ->
                NpCategoryRow(
                    category.key.builtInLabel() ?: category.name,
                    selected = category.key == state.selectedCategory,
                    onClick = { onSelect(category.key) },
                    favorite = category.key == MergedCategory.Favorites.key,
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

@Composable
@Suppress("LongParameterList")
internal fun PosterGrid(
    posters: LazyPagingItems<PosterItem>,
    marks: GridMarks,
    onOpen: (Long) -> Unit,
    focus: GridFocus,
    selection: Any,
    columns: Int,
    showSort: Boolean = true,
) {
    val ratings = rememberNpRatingFormat()
    val texts = rememberPosterTexts()
    val grid = rememberLazyGridState()
    StartsAtTheTop(grid, selection)
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = grid,
        // 5 columns of posters beside the categories, now that the rail is closed to its icons.
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        modifier = Modifier.npFocusRoom().focusRestorer(),
        // Room for the focused poster to grow without being cut at the edges.
        contentPadding = npFocusRoomPadding(bottom = NpDimens.SafeVertical),
    ) {
        // No key: the cards stay by position. A new category or sort then gives its titles to the cards on
        // screen instead of throwing them away and building 15 new ones (Wholphin does the same). With the
        // ids as keys, building the nodes was the largest part of the change.
        items(posters.itemCount, contentType = posters.itemContentType { "poster" }) { index ->
            val poster = posters[index] ?: return@items
            if (index == 0) LandsOnFirstPoster(focus)
            val sortFocus = focus.sort.takeIf { showSort && index < columns }
            NpCard(
                title = poster.title,
                onClick = { onOpen(poster.id) },
                modifier = Modifier.gridPoster(index, poster.posterUrl, focus, sortFocus),
                subtitle = poster.year?.toString(),
                badge = texts.newBadge.takeIf { marks.badges.isNew(poster.id) },
                newEpisodes = newEpisodesText(marks.badges.episodesFor(poster.id)),
                rating = poster.rating?.let(ratings::format) ?: texts.noRating.takeIf { poster.qualities.isNotEmpty() },
                qualities = poster.qualities.map { NpMark(it, highlighted = it == HIGHLIGHTED_QUALITY) },
                tags = texts.tags(poster, marks.seasonCounts[poster.id]),
                favorite = poster.id in marks.favoriteIds,
                progress = marks.progress[poster.id],
                poster = { NpRemoteImage(poster.posterUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
            )
        }
    }
}

/**
 * The first poster takes the focus itself, once it is laid out: asked from the screen as soon as the
 * titles arrive, it was not always there yet and the focus stayed elsewhere.
 */
@Composable
private fun LandsOnFirstPoster(focus: GridFocus) {
    LaunchedEffect(Unit) {
        withFrameNanos {}
        focus.landOnFirstPoster()
    }
}

/** Focus of a poster in the grid, and its image behind the screen while focused. */
private fun Modifier.gridPoster(index: Int, posterUrl: String?, focus: GridFocus, sort: FocusRequester?): Modifier =
    then(if (index == 0) Modifier.focusRequester(focus.firstPoster) else Modifier)
        .npBackdropSource(focus.backdrop, posterUrl)
        // ▲ from the first row goes to the sort (or the tabs), which sits on the right above the grid.
        .focusProperties { if (sort != null) up = sort }

/**
 * Another category or sort starts at the top of the grid. Not when the screen is built again with the
 * same one (after the player): the grid keeps where it was then.
 */
@Composable
private fun StartsAtTheTop(
    grid: LazyGridState,
    selection: Any,
) {
    val shown = rememberSaveable { mutableStateOf(selection.toString()) }
    LaunchedEffect(selection) {
        val key = selection.toString()
        if (key != shown.value) {
            shown.value = key
            grid.scrollToItem(0)
        }
    }
}

/** Where the screen lands, where ▲ goes from the first row of posters, and the poster behind it all. */
internal class GridFocus(val backdrop: NpBackdropState) {
    val firstPoster = FocusRequester()
    val sort = FocusRequester()
    private var landed = false

    /**
     * Lands on the first poster when the screen opens: choosing a title is what people come for. Once
     * only: a new category or scrolling back to the top leaves the focus where the user put it.
     */
    fun landOnFirstPoster() {
        if (!landed) landed = firstPoster.requestFocus()
    }
}

private fun VodSort.label() =
    when (this) {
        VodSort.NEWEST -> R.string.vod_sort_newest
        VodSort.TOP_RATED -> R.string.vod_sort_top_rated
        VodSort.ALPHABETICAL -> R.string.vod_sort_alphabetical
    }

private const val COLUMNS = 5

@Composable
fun VodGridUiState.selectedCategoryLabel(): String? = selectedCategory.builtInLabel() ?: selectedName

@Composable
private fun String?.builtInLabel(): String? =
    when (this) {
        VodSelection.Newest.key -> stringResource(R.string.vod_category_newest)
        MergedCategory.Favorites.key -> stringResource(R.string.vod_category_favorites)
        MergedCategory.Recent.key -> stringResource(R.string.vod_category_recent)
        else -> null
    }

/** The only quality drawn in the accent: the others read as plainly as the rating. */
private val HIGHLIGHTED_QUALITY = ProviderTitle.label(Quality.UHD)
private val CategoryWidth = 160.dp
