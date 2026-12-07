package io.github.nadfri.nadfriptv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.R
import io.github.nadfri.nadfriptv.core.designsystem.component.NpNavItem
import io.github.nadfri.nadfriptv.core.designsystem.component.NpNavigationScaffold

/** The frame of every screen: the navigation rail on the left of a main screen, none for the others. */
@Composable
internal fun MainShell(
    backStack: List<NavKey>,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val labels = MainTab.entries.map { stringResource(it.label) }
    val items =
        remember(labels) {
            MainTab.entries.mapIndexed {
                index,
                tab,
                ->
                NpNavItem(tab.name, labels[index], tab.icon)
            }
        }
    NpNavigationScaffold(
        items = items,
        selectedId = MainTab.of(backStack)?.name,
        onSelect = { item -> onSelect(MainTab.valueOf(item.id)) },
        appName = stringResource(R.string.app_name),
        modifier = modifier,
        showBackdrop = !backStack.last().isVodSheet,
        content = content,
    )
}
