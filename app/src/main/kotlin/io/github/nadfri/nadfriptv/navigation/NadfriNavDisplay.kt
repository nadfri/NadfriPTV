package io.github.nadfri.nadfriptv.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.feature.home.HomeTarget
import io.github.nadfri.nadfriptv.ui.ComingSoonScreen
import io.github.nadfri.nadfriptv.ui.SyncNoticeHost
import io.github.nadfri.nadfriptv.feature.epg.GuideRoute as GuideScreenRoute
import io.github.nadfri.nadfriptv.feature.home.HomeRoute as HomeScreenRoute
import io.github.nadfri.nadfriptv.feature.home.SeeAllRoute as SeeAllScreenRoute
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
    val tabReset = TabReset.remember()
    val openTab: (MainTab) -> Unit = { tab -> tabReset.open(backStack, tab) }
    var askExit by rememberSaveable { mutableStateOf(false) }
    // Back on the last screen would close the app: ask first.
    BackHandler(enabled = backStack.size == 1 && !askExit) { askExit = true }
    // One rail for every main screen, kept while the screens change under it.
    MainShell(backStack, openTab, modifier) { Screens(backStack, openTab, tabReset) { askExit = true } }
    SyncNoticeHost(hidden = backStack.last().hidesSyncNotice)
    if (askExit) ExitConfirmation(onExit = { activity?.finish() }, onStay = { askExit = false })
}

@Composable
private fun Screens(
    backStack: NavBackStack<NavKey>,
    openTab: (MainTab) -> Unit,
    tabReset: TabReset,
    askExit: () -> Unit,
) {
    val gallery = remember { GalleryOwner() }
    val entries =
        remember(backStack) {
            entryProvider {
                onboardingEntries(backStack, openTab)
                mainEntries(backStack::add)
                galleryEntries(backStack, gallery)
                vodEntries(backStack::add)
                searchEntries(backStack::add)
                playerEntries(close = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) })
            }
        }
    // The screen on top; the ones a sheet covers stay built underneath (SheetOver).
    val sheetOver =
        remember(backStack) { SheetOver.decorator<NavKey> { backStack.lastOrNull()?.let(entries)?.contentKey } }
    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else askExit()
        },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
                remember(tabReset) { tabReset.decorator() },
                sheetOver,
            ),
        sceneStrategies = listOf(SheetOver.strategy()),
        transitionSpec = ScreenChange.forward(),
        popTransitionSpec = ScreenChange.forward(),
        predictivePopTransitionSpec = ScreenChange.back(),
        entryProvider = entries,
    )
}

private fun EntryProviderScope<NavKey>.onboardingEntries(
    backStack: NavBackStack<NavKey>,
    openTab: (MainTab) -> Unit,
) {
    entry<ConnectionRoute> { ConnectionScreenRoute(onConnected = { backStack.replaceWith(listOf(SyncRoute(it))) }) }
    entry<SyncRoute> { route -> SyncScreenRoute(route.playlistId, onStartWatching = { openTab(MainTab.HOME) }) }
}

/** The screens shown with the rail; what is not built yet shows « bientôt disponible ». */
private fun EntryProviderScope<NavKey>.mainEntries(open: (NavKey) -> Unit) {
    entry<HomeRoute> {
        HomeScreenRoute(
            onOpen = { open(it.sheet()) },
            onPlay = { target, fromStart -> target.playStack(fromStart).forEach(open) },
            onSeeAll = { ranking, type -> open(SeeAllRoute(ranking, type)) },
        )
    }
    entry<SeeAllRoute> { route ->
        SeeAllScreenRoute(route.ranking, route.type, onOpen = { type, id -> open(sheetOf(type, id)) })
    }
    entry<GuideRoute> { GuideScreenRoute(onPlay = { open(channelPlayer(it)) }) }
    entry<ComingSoonRoute> { route -> ComingSoonScreen(route.place) }
}

/**
 * What « Reprendre » opens on Home: the player over the title's sheet, so Back leaves the player for the
 * sheet (another episode, the seasons) and then Home. A series card without episode opens its sheet only.
 */
internal fun HomeTarget.playStack(fromStart: Boolean): List<NavKey> =
    when (this) {
        is HomeTarget.Movie -> listOf(sheet(), PlayerRoute(PlayKind.MOVIE, id, start = startOf(fromStart)))
        is HomeTarget.Episode ->
            listOf(sheet(), PlayerRoute(PlayKind.EPISODE, episodeId, seriesId, startOf(fromStart)))
        is HomeTarget.Series -> listOf(sheet())
    }

/** The sheet a Home card leads to: an episode opens its series. */
private fun HomeTarget.sheet(): NavKey =
    when (this) {
        is HomeTarget.Movie -> MovieSheetRoute(id)
        is HomeTarget.Series -> SeriesSheetRoute(id)
        is HomeTarget.Episode -> SeriesSheetRoute(seriesId)
    }

/** The sheet of a film or series picked on « Voir tout ». */
private fun sheetOf(
    type: ContentType,
    id: Long,
): NavKey = if (type == ContentType.SERIES) SeriesSheetRoute(id) else MovieSheetRoute(id)

/**
 * Screens where the end of an automatic update is not announced: Home says it in its update line, the
 * player must stay clear, and the first sync has its own screen.
 */
internal val NavKey.hidesSyncNotice: Boolean
    get() =
        this is HomeRoute ||
            this is PlayerRoute ||
            this is LivePlayerRoute ||
            this is SyncRoute ||
            this is ConnectionRoute

/** Replaces the whole stack: Back then follows [routes], never a screen left behind. */
internal fun MutableList<NavKey>.replaceWith(routes: List<NavKey>) {
    clear()
    addAll(routes)
}
