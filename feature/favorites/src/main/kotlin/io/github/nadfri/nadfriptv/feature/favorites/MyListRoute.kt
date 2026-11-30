package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Ma liste; [onOpen] leads to a sheet, or plays a channel. */
@Composable
fun MyListRoute(
    onOpen: (MyListTarget) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpen) { MyListActions(viewModel::onSelectFilter, onOpen) }
    MyListScreen(state, actions, modifier)
}
