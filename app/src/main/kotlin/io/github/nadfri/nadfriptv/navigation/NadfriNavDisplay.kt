package io.github.nadfri.nadfriptv.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.nadfri.nadfriptv.ui.PlaceholderScreen
import io.github.nadfri.nadfriptv.feature.onboarding.connection.ConnectionRoute as ConnectionScreenRoute
import io.github.nadfri.nadfriptv.feature.onboarding.sync.SyncRoute as SyncScreenRoute

/** The app's screens and how they lead to one another. */
@Composable
fun NadfriNavDisplay(
    start: NavKey,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(start)
    val activity = LocalActivity.current

    /** Replaces the whole stack: Back from the next screen leaves the app instead of returning here. */
    fun goTo(route: NavKey) {
        backStack.clear()
        backStack.add(route)
    }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else activity?.finish() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                entry<ConnectionRoute> { ConnectionScreenRoute(onConnected = { goTo(SyncRoute(it)) }) }
                entry<SyncRoute> { route -> SyncScreenRoute(route.playlistId, onStartWatching = { goTo(HomeRoute) }) }
                entry<HomeRoute> { PlaceholderScreen() }
            },
    )
}
