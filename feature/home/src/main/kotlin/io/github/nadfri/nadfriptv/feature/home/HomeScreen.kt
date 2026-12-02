package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.component.NpFocusBackdrop
import io.github.nadfri.nadfriptv.core.designsystem.component.npBackdropSource
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.TitleRanking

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
    onSeeAll: (TitleRanking) -> Unit = {},
) {
    val firstFocus = remember { FocusRequester() }
    val backdrop = rememberNpBackdropState()
    Box(modifier.fillMaxSize()) {
        NpFocusBackdrop(backdrop)
        LazyColumn(
            modifier = Modifier.fillMaxSize().focusRestorer(),
            contentPadding = PaddingValues(horizontal = NpDimens.SpaceXl, vertical = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
            cacheWindow = HomeCacheWindow,
        ) {
            item(key = "update", contentType = "update") { UpdateLine(state, onUpdateNow) }
            state.resume.firstOrNull()?.let { last ->
                item(key = "hero", contentType = "hero") {
                    ResumeHero(last, state.now, onPlay, Modifier.npBackdropSource(backdrop, last.posterUrl), firstFocus)
                }
            }
            cardRows(
                state,
                HomeCardActions(onOpen, backdrop, onSeeAll),
                if (state.resume.isEmpty()) firstFocus else null,
            )
            if (state.isEmpty) {
                item(key = "empty", contentType = "empty") { EmptyHome() }
            }
        }
    }
    val hasCard = !state.isEmpty && !state.loading
    LaunchedEffect(hasCard) {
        // Land on content, not on « Mettre à jour », when the screen opens.
        if (hasCard) firstFocus.requestFocus()
    }
}

private fun LazyListScope.cardRows(
    state: HomeUiState,
    actions: HomeCardActions,
    firstFocus: FocusRequester?,
) {
    val rest = state.resume.drop(1)
    if (rest.isNotEmpty()) {
        item(key = "resume", contentType = "row") { ResumeRow(rest, actions) }
    }
    // With nothing to resume, the focus lands on the first row there is.
    val newsFocus = firstFocus?.takeIf { state.newEpisodes.isNotEmpty() }
    if (state.newEpisodes.isNotEmpty()) {
        item(key = "new-episodes", contentType = "row") { NewEpisodesRow(state.newEpisodes, actions, newsFocus) }
    }
    val newestFocus = firstFocus?.takeIf { newsFocus == null && state.newest.isNotEmpty() }
    if (state.newest.isNotEmpty()) {
        item(key = "newest", contentType = "row") {
            PosterRow(TitleRanking.NEWEST, state.newest, actions, newestFocus)
        }
    }
    if (state.topRated.isNotEmpty()) {
        item(key = "top", contentType = "row") {
            PosterRow(
                TitleRanking.TOP_RATED,
                state.topRated,
                actions,
                firstFocus.takeIf { newsFocus == null && newestFocus == null },
            )
        }
    }
}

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
    val onSeeAll: (TitleRanking) -> Unit = {},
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
