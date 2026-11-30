package io.github.nadfri.nadfriptv.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.nadfri.nadfriptv.feature.home.HomeTarget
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
    var askExit by rememberSaveable { mutableStateOf(false) }
    // Back on the last screen would close the app: ask first.
    BackHandler(enabled = backStack.size == 1 && !askExit) { askExit = true }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = {
            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else askExit = true
        },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        transitionSpec = ScreenChange.forward(),
        popTransitionSpec = ScreenChange.forward(),
        predictivePopTransitionSpec = ScreenChange.back(),
        entryProvider =
            entryProvider {
                onboardingEntries(backStack, openTab)
                mainEntries(openTab, backStack::add)
                vodEntries(openTab, backStack::add)
                playerEntries(close = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) })
            },
    )
    if (askExit) ExitConfirmation(onExit = { activity?.finish() }, onStay = { askExit = false })
}

private fun EntryProviderScope<NavKey>.onboardingEntries(
    backStack: NavBackStack<NavKey>,
    openTab: (MainTab) -> Unit,
) {
    entry<ConnectionRoute> { ConnectionScreenRoute(onConnected = { backStack.replaceWith(listOf(SyncRoute(it))) }) }
    entry<SyncRoute> { route -> SyncScreenRoute(route.playlistId, onStartWatching = { openTab(MainTab.HOME) }) }
}

/** The screens with the rail; what is not built yet shows « bientôt disponible ». */
private fun EntryProviderScope<NavKey>.mainEntries(
    openTab: (MainTab) -> Unit,
    open: (NavKey) -> Unit,
) {
    entry<HomeRoute> {
        MainShell(MainTab.HOME, openTab) {
            HomeScreenRoute(onOpen = { open(it.sheet()) }, onPlay = {
                target,
                fromStart,
                ->
                open(target.player(fromStart))
            })
        }
    }
    entry<LiveRoute> { MainShell(MainTab.LIVE, openTab) { LiveScreenRoute(onPlay = { open(channelPlayer(it)) }) } }
    entry<GuideRoute> {
        MainShell(
            MainTab.GUIDE,
            openTab,
        ) { GuideScreenRoute(onPlay = { open(channelPlayer(it)) }) }
    }
    entry<ComingSoonRoute> { route ->
        val tab = MainTab.of(route)
        if (tab == null) ComingSoonScreen(route.place) else MainShell(tab, openTab) { ComingSoonScreen(route.place) }
    }
}

/** What « Reprendre » plays on Home: a series card without episode opens its sheet instead. */
private fun HomeTarget.player(fromStart: Boolean): NavKey =
    when (this) {
        is HomeTarget.Movie -> PlayerRoute(PlayKind.MOVIE, id, start = startOf(fromStart))
        is HomeTarget.Episode -> PlayerRoute(PlayKind.EPISODE, episodeId, seriesId, startOf(fromStart))
        is HomeTarget.Series -> SeriesSheetRoute(id)
    }

/** The sheet a Home card leads to: an episode opens its series. */
private fun HomeTarget.sheet(): NavKey =
    when (this) {
        is HomeTarget.Movie -> MovieSheetRoute(id)
        is HomeTarget.Series -> SeriesSheetRoute(id)
        is HomeTarget.Episode -> SeriesSheetRoute(seriesId)
    }

/** Replaces the whole stack: Back then follows [routes], never a screen left behind. */
private fun NavBackStack<NavKey>.replaceWith(routes: List<NavKey>) {
    clear()
    addAll(routes)
}
