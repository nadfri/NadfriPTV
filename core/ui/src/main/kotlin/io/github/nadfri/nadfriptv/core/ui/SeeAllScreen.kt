package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpFocusBackdrop
import io.github.nadfri.nadfriptv.core.designsystem.component.NpTabs
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpBackdropState
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.ContentType

/** « Voir tout »: films or series ([type]), and the marks of their posters. */
@Immutable
data class SeeAllUiState(
    val type: ContentType = ContentType.MOVIE,
    val marks: GridMarks = GridMarks(),
    val loading: Boolean = true,
)

@Immutable
data class SeeAllActions(
    val onSelectType: (ContentType) -> Unit = {},
    val onOpen: (type: ContentType, id: Long) -> Unit = { _, _ -> },
)

/**
 * « Voir tout » of a Home row, without state: every film or series of the playlist in one vertical
 * grid, whatever its category, with « Films » and « Séries » tabs. [title] is the row's
 * (« Nouveautés », « Les mieux notés »).
 */
@Composable
fun SeeAllScreen(
    title: String,
    state: SeeAllUiState,
    posters: LazyPagingItems<PosterItem>,
    actions: SeeAllActions,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberNpBackdropState()
    val focus = remember(backdrop) { GridFocus(backdrop) }
    Box(modifier.fillMaxSize()) {
        NpFocusBackdrop(focus.backdrop)
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = NpDimens.SpaceXl, end = NpDimens.SpaceXl, top = NpDimens.SafeVertical),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL),
        ) {
            SeeAllHeader(title, state.type, actions, focus)
            val read = posters.loadState.refresh is LoadState.NotLoading
            if (!state.loading && read && posters.itemCount == 0) {
                Text(
                    stringResource(R.string.see_all_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = NpTheme.colors.textTertiary,
                )
            }
            // Another tab: the old posters stay under the veil until the new ones come, as in the grids.
            val veil = rememberPosterVeil(posters.loadState.refresh is LoadState.Loading && posters.itemCount > 0)
            Box {
                PosterGrid(posters, state.marks, { actions.onOpen(state.type, it) }, focus, state.type, COLUMNS)
                PosterVeilOverlay(veil, Modifier.matchParentSize())
            }
        }
    }
}

@Composable
private fun SeeAllHeader(
    title: String,
    type: ContentType,
    actions: SeeAllActions,
    focus: GridFocus,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge,
            color = NpTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        NpTabs(
            listOf(stringResource(R.string.see_all_movies), stringResource(R.string.see_all_series)),
            selectedIndex = Tabs.indexOf(type),
            onSelect = { actions.onSelectType(Tabs[it]) },
            selectedFocus = focus.sort,
        )
    }
}

private val Tabs = listOf(ContentType.MOVIE, ContentType.SERIES)

/** Six posters a row: the width of the screen beside the closed rail, no category column here. */
private const val COLUMNS = 6
