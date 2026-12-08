package io.github.nadfri.nadfriptv.feature.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMark
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMoreBelow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpCardTextsHeight
import io.github.nadfri.nadfriptv.core.designsystem.focus.NpNoFocusScroll
import io.github.nadfri.nadfriptv.core.designsystem.focus.npWholeItem
import io.github.nadfri.nadfriptv.core.designsystem.focus.rememberNpWholeItems
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.LocalNpPosterHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.npPosterWidth
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.ui.WholeRows

/**
 * The results, films, series and channels mixed, in one vertical grid of posters (nothing scrolls
 * sideways). A new search starts at its top.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SearchGrid(
    items: List<SearchItem>,
    onOpen: (SearchItem) -> Unit,
    firstResult: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val grid = rememberLazyGridState()
    val whole = rememberNpWholeItems(grid)
    LaunchedEffect(items.firstOrNull()?.key) { grid.scrollToItem(0) }
    BoxWithConstraints(modifier) {
        val size = rememberSearchSize(constraints)
        CompositionLocalProvider(
            LocalNpPosterHeight provides size.posterHeight,
            // Focus scrolls the grid by whole rows (npWholeItem), never to the middle of one.
            LocalBringIntoViewSpec provides NpNoFocusScroll,
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(COLUMNS),
                state = grid,
                modifier = Modifier.width(size.gridWidth).fillMaxHeight().focusRestorer(),
                contentPadding = PaddingValues(top = NpDimens.FocusRoom, bottom = NpDimens.SafeVertical),
                verticalArrangement = Arrangement.spacedBy(RowSpacing),
                horizontalArrangement = Arrangement.spacedBy(CardGap),
            ) {
                items(items.size, key = { items[it].key }, contentType = { items[it].kind }) { index ->
                    val first = if (index == 0) Modifier.focusRequester(firstResult) else Modifier
                    SearchCard(items[index], onOpen, first.npWholeItem(whole, index))
                }
            }
        }
        NpMoreBelow(grid, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SearchCard(
    item: SearchItem,
    onOpen: (SearchItem) -> Unit,
    modifier: Modifier,
) {
    val ratings = rememberNpRatingFormat()
    NpCard(
        title = item.title,
        onClick = { onOpen(item) },
        modifier = modifier,
        subtitle = item.year?.toString(),
        badge = stringResource(kindLabel(item.kind)),
        rating = item.rating?.let(ratings::format),
        qualities = item.qualities.map { NpMark(it, highlighted = it == HIGHLIGHTED_QUALITY) },
        poster = {
            if (item.kind == SearchKind.CHANNEL) {
                // A logo on the card's surface, whole: a channel has no poster.
                Box(Modifier.fillMaxSize().padding(NpDimens.SpaceM), contentAlignment = Alignment.Center) {
                    NpRemoteImage(
                        item.imageUrl,
                        NpDimens.PosterWidth,
                        NpDimens.PosterWidth,
                        contentScale = ContentScale.Fit,
                    )
                }
            } else {
                NpRemoteImage(item.imageUrl, NpDimens.PosterWidth, NpDimens.PosterHeight)
            }
        },
    )
}

internal fun kindLabel(kind: SearchKind): Int =
    when (kind) {
        SearchKind.CHANNEL -> R.string.search_kind_channel
        SearchKind.MOVIE -> R.string.search_kind_movie
        SearchKind.SERIES -> R.string.search_kind_series
    }

/** The posters of the grid and the width of the [COLUMNS] cards they make side by side. */
@Immutable
private data class SearchSize(val posterHeight: Dp, val gridWidth: Dp)

/**
 * Posters small enough for [COLUMNS] of them to fit side by side and for two rows at least to fit
 * whole under the filters; full size when they fit already (as on Favoris).
 */
@Composable
private fun rememberSearchSize(constraints: Constraints): SearchSize {
    val density = LocalDensity.current
    val texts = rememberNpCardTextsHeight()
    return remember(constraints.maxWidth, constraints.maxHeight, texts, density) {
        with(density) {
            val spacing = RowSpacing.roundToPx()
            val available =
                if (constraints.hasBoundedHeight) {
                    constraints.maxHeight - (NpDimens.FocusRoom + NpDimens.SafeVertical).roundToPx()
                } else {
                    Int.MAX_VALUE / 2
                }
            val rows = WholeRows.fit(available, texts, spacing, NpDimens.PosterHeight.roundToPx())
            val byWidth =
                if (constraints.hasBoundedWidth) {
                    val card = (constraints.maxWidth.toDp() - CardGap * (COLUMNS - 1)) / COLUMNS
                    NpDimens.PosterHeight * (card / NpDimens.PosterWidth)
                } else {
                    NpDimens.PosterHeight
                }
            val poster = minOf(rows.posterPx.toDp(), byWidth)
            SearchSize(poster, npPosterWidth(poster) * COLUMNS + CardGap * (COLUMNS - 1))
        }
    }
}

/** Posters a row, as on Home and Favoris: the columns of the screens line up. */
private const val COLUMNS = 7

private val CardGap = NpDimens.SpaceL

private val RowSpacing = NpDimens.SpaceL

/** The only quality drawn in the accent, as in the other grids. */
private const val HIGHLIGHTED_QUALITY = "4K"
