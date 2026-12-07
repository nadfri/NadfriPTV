package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.ui.SeeAllActions
import io.github.nadfri.nadfriptv.core.ui.SeeAllScreen

/** « Voir tout » of the Home row in [ranking], first on [type]; [onOpen] opens the sheet of a film or series. */
@Composable
fun SeeAllRoute(
    ranking: TitleRanking,
    type: ContentType,
    onOpen: (type: ContentType, id: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel =
        hiltViewModel<SeeAllViewModel, SeeAllViewModel.Factory>(key = "$ranking-$type") {
            it.create(ranking, type)
        }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val posters = viewModel.posters.collectAsLazyPagingItems()
    val actions = remember(viewModel, onOpen) { SeeAllActions(viewModel::onSelectType, onOpen) }
    SeeAllScreen(stringResource(ranking.title), state, posters, actions, modifier)
}

/** The page has the name of the Home row it comes from. */
internal val TitleRanking.title
    get() =
        when (this) {
            TitleRanking.NEWEST -> R.string.home_newest
            TitleRanking.TOP_RATED -> R.string.home_top_rated
        }
