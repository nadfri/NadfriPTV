package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import io.github.nadfri.nadfriptv.core.designsystem.component.NpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCard
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMark
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.component.npBackdropSource
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpCardTextsHeight
import io.github.nadfri.nadfriptv.core.designsystem.focus.NpScrollOnlyIfHidden
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.Quality

@OptIn(ExperimentalFoundationApi::class)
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
    val texts = rememberPosterTexts()
    val grid = rememberLazyGridState()
    StartsAtTheTop(grid, selection)
    BoxWithConstraints {
        val fit = rememberWholeRows(constraints)
        val density = LocalDensity.current
        val size =
            remember(
                fit,
                density,
                onOpen,
            ) { with(density) { CardSize(fit.cardPx.toDp(), fit.posterPx.toDp(), onOpen) } }
        // Scrolls by whole rows: the grid is exactly as high as its rows, and the margin is its focus room.
        val scroll = remember(density) { NpScrollOnlyIfHidden(with(density) { NpDimens.FocusRoom.toPx() }) }
        CompositionLocalProvider(LocalBringIntoViewSpec provides scroll) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = grid,
                horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
                verticalArrangement = Arrangement.spacedBy(RowSpacing),
                modifier = Modifier.height(with(density) { fit.gridPx.toDp() }).npFocusRoom().focusRestorer(),
                // Room for the focused poster's ring without being cut at the edges.
                contentPadding = npFocusRoomPadding(),
            ) {
                // No key: the cards stay by position. A new category or sort then gives its titles to the cards
                // on screen instead of throwing them away and building 15 new ones (Wholphin does the same).
                // With the ids as keys, building the nodes was the largest part of the change.
                items(posters.itemCount, contentType = posters.itemContentType { "poster" }) { index ->
                    val poster = posters[index] ?: return@items
                    if (index == 0) LandsOnFirstPoster(focus)
                    val sortFocus = focus.sort.takeIf { showSort && index < columns }
                    GridCard(
                        poster,
                        marks,
                        texts,
                        size,
                        Modifier.height(size.card).gridPoster(index, poster.posterUrl, focus, sortFocus),
                    )
                }
            }
        }
    }
}

/** Height of a card and of its poster in the grid, and what choosing it does. */
@Immutable
private class CardSize(val card: Dp, val poster: Dp, val onOpen: (Long) -> Unit)

@Composable
private fun GridCard(
    poster: PosterItem,
    marks: GridMarks,
    texts: PosterTexts,
    size: CardSize,
    modifier: Modifier,
) {
    val ratings = rememberNpRatingFormat()
    NpCard(
        title = poster.title,
        onClick = { size.onOpen(poster.id) },
        modifier = modifier,
        subtitle = poster.year?.toString(),
        badge = texts.newBadge.takeIf { marks.badges.isNew(poster.id) },
        newEpisodes = newEpisodesText(marks.badges.episodesFor(poster.id)),
        rating = poster.rating?.let(ratings::format) ?: texts.noRating.takeIf { poster.qualities.isNotEmpty() },
        qualities = poster.qualities.map { NpMark(it, highlighted = it == HIGHLIGHTED_QUALITY) },
        tags = texts.tags(poster, marks.seasonCounts[poster.id]),
        favorite = poster.id in marks.favoriteIds,
        progress = marks.progress[poster.id],
        posterHeight = size.poster,
        poster = { NpRemoteImage(poster.posterUrl, NpDimens.PosterWidth, NpDimens.PosterHeight) },
    )
}

/**
 * Whole rows in the height the grid is given, less the safe area at the bottom of the screen: the next
 * row starts past the grid's edge, so no half card ever shows.
 */
@Composable
private fun rememberWholeRows(constraints: Constraints): WholeRows {
    val density = LocalDensity.current
    val textsPx = rememberNpCardTextsHeight()
    return remember(constraints.maxHeight, textsPx, density) {
        with(density) {
            val poster = NpDimens.PosterHeight.roundToPx()
            val spacing = RowSpacing.roundToPx()
            val available =
                if (constraints.hasBoundedHeight) {
                    constraints.maxHeight - NpDimens.SafeVertical.roundToPx()
                } else {
                    WholeRows.MIN_ROWS * (poster + textsPx + spacing)
                }
            WholeRows.fit(available, textsPx, spacing, poster)
        }
    }
}

private val RowSpacing = NpDimens.SpaceL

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

/** The only quality drawn in the accent: the others read as plainly as the rating. */
private val HIGHLIGHTED_QUALITY = ProviderTitle.label(Quality.UHD)
