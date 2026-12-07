package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.component.NpFocusBackdrop
import io.github.nadfri.nadfriptv.core.designsystem.component.npBackdropSource
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpCardTextsHeight
import io.github.nadfri.nadfriptv.core.designsystem.focus.NpNoFocusScroll
import io.github.nadfri.nadfriptv.core.designsystem.focus.NpWholeItems
import io.github.nadfri.nadfriptv.core.designsystem.focus.npWholeItem
import io.github.nadfri.nadfriptv.core.designsystem.focus.rememberNpWholeItems
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpLineHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.LocalNpPosterHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.ui.WholeRows

/**
 * Home (SPEC-UX screen 03), without state: the update line, the last thing watched, then rows of
 * at most [ROW_SIZE] cards. Everything scrolls vertically; no row ever scrolls sideways.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onUpdateNow: () -> Unit,
    onOpen: (HomeTarget) -> Unit,
    onPlay: (target: HomeTarget, fromStart: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onSeeAll: (TitleRanking, ContentType) -> Unit = { _, _ -> },
) {
    val firstFocus = remember { FocusRequester() }
    val backdrop = rememberNpBackdropState()
    val list = rememberLazyListState()
    val whole = rememberNpWholeItems(list)
    BoxWithConstraints(modifier.fillMaxSize()) {
        NpFocusBackdrop(backdrop)
        CompositionLocalProvider(
            LocalNpPosterHeight provides rememberHomePosterHeight(constraints),
            // Focus scrolls the list by whole rows (npWholeItem), never to the middle of one.
            LocalBringIntoViewSpec provides NpNoFocusScroll,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().focusRestorer(),
                state = list,
                contentPadding = PaddingValues(horizontal = NpDimens.SpaceXl, vertical = NpDimens.SafeVertical),
                // Between a title and its cards; titles and the hero add the rest of the space between rows.
                verticalArrangement = Arrangement.spacedBy(SectionTitleGap),
                cacheWindow = HomeCacheWindow,
            ) {
                val items = WholeHomeItems(this, whole)
                items.add("update", "update") { UpdateLine(state.update, state.now, onUpdateNow) }
                items.hero(state, onPlay, backdrop, firstFocus)
                items.cardRows(
                    state,
                    HomeCardActions(onOpen, backdrop, onSeeAll),
                    if (state.resume.isEmpty()) firstFocus else null,
                )
                if (state.isEmpty) items.add("empty", "empty") { EmptyHome() }
            }
        }
    }
    LandsOnFirstRow(hasCard = !state.isEmpty && !state.loading, list, firstFocus)
}

/**
 * Opens on the first row, not on « Mettre à jour » (just above, one ▲ away): two rows of cards fit
 * the screen whole, the update line on top of them did not.
 */
@Composable
private fun LandsOnFirstRow(
    hasCard: Boolean,
    list: LazyListState,
    firstFocus: FocusRequester,
) {
    LaunchedEffect(hasCard) {
        if (!hasCard) return@LaunchedEffect
        if (list.firstVisibleItemIndex == 0) list.scrollToItem(FIRST_CONTENT)
        firstFocus.requestFocus()
    }
}

/** Adds the items of Home in order, each one seen only whole (see `npWholeItem`). */
private class WholeHomeItems(
    private val scope: LazyListScope,
    private val whole: NpWholeItems,
) {
    private var count = 0

    fun add(
        key: String,
        contentType: String,
        content: @Composable () -> Unit,
    ) {
        val index = count++
        scope.item(key = key, contentType = contentType) {
            Box(Modifier.npWholeItem(whole, index)) { content() }
        }
    }

    /** A row of cards under its title: the cards are shown whole with their title. */
    fun addSection(
        key: String,
        title: @Composable () -> Unit,
        cards: @Composable () -> Unit,
    ) {
        val top = count
        add("$key-title", "title", title)
        val index = count++
        scope.item(key = key, contentType = "row") {
            Box(Modifier.npWholeItem(whole, index, top)) { cards() }
        }
    }
}

/** The last thing watched, large, when there is one. */
private fun WholeHomeItems.hero(
    state: HomeUiState,
    onPlay: (target: HomeTarget, fromStart: Boolean) -> Unit,
    backdrop: NpBackdropState,
    firstFocus: FocusRequester,
) {
    val last = state.resume.firstOrNull() ?: return
    add("hero", "hero") {
        ResumeHero(
            last,
            state.now,
            onPlay,
            Modifier.padding(top = SectionSpacing - SectionTitleGap).npBackdropSource(backdrop, last.posterUrl),
            firstFocus,
        )
    }
}

private fun WholeHomeItems.cardRows(
    state: HomeUiState,
    actions: HomeCardActions,
    firstFocus: FocusRequester?,
) {
    val rest = state.resume.drop(1)
    if (rest.isNotEmpty()) {
        addSection("resume", {
            SectionTitle(
                stringResource(R.string.home_continue_watching),
                stringResource(R.string.home_continue_watching_hint),
            )
        }) { ResumeRow(rest, actions) }
    }
    // With nothing to resume, the focus lands on the first row there is.
    val newsFocus = firstFocus?.takeIf { state.newEpisodes.isNotEmpty() }
    if (state.newEpisodes.isNotEmpty()) {
        addSection("new-episodes", {
            SectionTitle(stringResource(R.string.home_new_episodes), stringResource(R.string.home_new_episodes_hint))
        }) { NewEpisodesRow(state.newEpisodes, actions, newsFocus) }
    }
    state.titleRows.forEachIndexed { index, row ->
        addSection(row.key, { TitleRowTitle(row) }) {
            PosterRow(row, actions, firstFocus.takeIf { newsFocus == null && index == 0 })
        }
    }
}

/**
 * Posters just small enough for two rows of cards, their titles included, to fit the screen whole
 * between the safe areas; full size when they fit already.
 */
@Composable
private fun rememberHomePosterHeight(constraints: Constraints): Dp {
    val density = LocalDensity.current
    val texts = rememberNpCardTextsHeight()
    val title = rememberNpLineHeight(MaterialTheme.typography.headlineMedium)
    return remember(constraints.maxHeight, texts, title, density) {
        with(density) {
            val poster = NpDimens.PosterHeight.roundToPx()
            val available =
                if (constraints.hasBoundedHeight) {
                    // Less the space a row's title keeps above itself, even the first one's.
                    constraints.maxHeight - 2 * NpDimens.SafeVertical.roundToPx() -
                        (SectionSpacing - SectionTitleGap).roundToPx()
                } else {
                    Int.MAX_VALUE / 2
                }
            val rows =
                WholeRows.fit(
                    availablePx = available,
                    textsPx = texts + title + SectionTitleGap.roundToPx(),
                    spacingPx = SectionSpacing.roundToPx(),
                    posterPx = poster,
                )
            rows.posterPx.toDp()
        }
    }
}

/** Between two rows: a row's title adds it above itself. */
internal val SectionSpacing = NpDimens.SpaceXl

/** Between a row's title and its cards (see `Section`). */
internal val SectionTitleGap = NpDimens.SpaceM

/** The update line is item 0: the content starts right after it. */
private const val FIRST_CONTENT = 1

@Composable
private fun EmptyHome() {
    Text(
        stringResource(R.string.home_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = NpTheme.colors.textSecondary,
    )
}

/** What a card does when chosen, and the backdrop it shows when focused. */
@Immutable
internal class HomeCardActions(
    val onOpen: (HomeTarget) -> Unit,
    val backdrop: NpBackdropState,
    /** « Voir tout » at the end of a row of titles. */
    val onSeeAll: (TitleRanking, ContentType) -> Unit = { _, _ -> },
)

/** Puts [requester] on the first card only, so the screen knows where to land. */
internal fun Modifier.firstFocus(requester: FocusRequester?, index: Int): Modifier =
    if (requester != null && index == 0) focusRequester(requester) else this

/**
 * Home is a handful of rows of cards, each composed and measured in one frame when it scrolls in
 * (≈ 140 ms on the Wanbo). Two screens ahead, the next rows are ready in the idle time between presses.
 */
@OptIn(ExperimentalFoundationApi::class)
private val HomeCacheWindow = LazyLayoutCacheWindow(aheadFraction = 2f, behindFraction = 0.5f)
