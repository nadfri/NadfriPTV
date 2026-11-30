package io.github.nadfri.nadfriptv.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.nadfri.nadfriptv.ui.ComingSoonScreen
import io.github.nadfri.nadfriptv.feature.epg.GuideRoute as GuideScreenRoute
import io.github.nadfri.nadfriptv.feature.home.HomeRoute as HomeScreenRoute
import io.github.nadfri.nadfriptv.feature.live.LiveRoute as LiveScreenRoute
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
    val openTab: (MainTab) -> Unit = { tab -> backStack.replaceWith(tab.backStack) }
    val comingSoon: (Upcoming) -> Unit = { backStack.add(ComingSoonRoute(it)) }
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
                onboardingEntries(backStack, openTab)
                mainEntries(openTab, comingSoon)
            },
    )
}

private fun EntryProviderScope<NavKey>.onboardingEntries(
    backStack: NavBackStack<NavKey>,
    openTab: (MainTab) -> Unit,
) {
    entry<ConnectionRoute> { ConnectionScreenRoute(onConnected = { backStack.replaceWith(listOf(SyncRoute(it))) }) }
    entry<SyncRoute> { route -> SyncScreenRoute(route.playlistId, onStartWatching = { openTab(MainTab.HOME) }) }
}

/** The screens with the rail, and what their cards open (not built yet: « bientôt disponible »). */
private fun EntryProviderScope<NavKey>.mainEntries(
    openTab: (MainTab) -> Unit,
    comingSoon: (Upcoming) -> Unit,
) {
    entry<HomeRoute> {
        MainShell(MainTab.HOME, openTab) {
            HomeScreenRoute(onOpen = { comingSoon(Upcoming.DETAILS) }, onPlay = { _, _ -> comingSoon(Upcoming.PLAYER) })
        }
    }
    entry<LiveRoute> { MainShell(MainTab.LIVE, openTab) { LiveScreenRoute(onPlay = { comingSoon(Upcoming.PLAYER) }) } }
    entry<GuideRoute> {
        MainShell(
            MainTab.GUIDE,
            openTab,
        ) { GuideScreenRoute(onPlay = { comingSoon(Upcoming.PLAYER) }) }
    }
    entry<ComingSoonRoute> { route ->
        val tab = MainTab.of(route)
        if (tab == null) ComingSoonScreen(route.place) else MainShell(tab, openTab) { ComingSoonScreen(route.place) }
    }
}

/** Replaces the whole stack: Back then follows [routes], never a screen left behind. */
private fun NavBackStack<NavKey>.replaceWith(routes: List<NavKey>) {
    clear()
    addAll(routes)
}
