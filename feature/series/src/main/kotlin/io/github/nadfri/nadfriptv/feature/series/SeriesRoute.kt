package io.github.nadfri.nadfriptv.feature.series

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpNumberFormat
import io.github.nadfri.nadfriptv.core.ui.VodGridActions
import io.github.nadfri.nadfriptv.core.ui.VodGridScreen
import io.github.nadfri.nadfriptv.core.ui.VodGridTexts
import io.github.nadfri.nadfriptv.core.ui.selectedCategoryLabel

/**
 * Séries of the active playlist; [onOpen] opens the sheet of a title, [onSearch] the search on this section
 * (« Rechercher » at the top of the categories).
 */
@Composable
fun SeriesRoute(
    onOpen: (id: Long) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    viewModel: SeriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val posters = viewModel.posters.collectAsLazyPagingItems()
    val numbers = rememberNpNumberFormat()
    val heading =
        state.selectedCategoryLabel()?.let {
            pluralStringResource(R.plurals.series_heading, state.count, it, numbers.format(state.count))
        }
    val empty =
        when {
            state.catalogEmpty -> R.string.series_empty
            state.favoritesSelected -> R.string.series_empty_favorites
            state.recentSelected -> R.string.series_empty_recent
            else -> R.string.series_empty_category
        }
    val actions =
        remember(viewModel, onOpen, onSearch) {
            VodGridActions(viewModel::onSelectCategory, viewModel::onSelectSort, onOpen, onSearch, viewModel::onUpdate)
        }
    VodGridScreen(
        state,
        posters,
        VodGridTexts(stringResource(R.string.series_title), heading, stringResource(empty)),
        actions,
        modifier,
    )
}
