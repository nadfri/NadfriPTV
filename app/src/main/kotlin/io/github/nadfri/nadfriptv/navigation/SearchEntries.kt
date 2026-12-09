package io.github.nadfri.nadfriptv.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.feature.search.SearchItem
import io.github.nadfri.nadfriptv.feature.search.SearchRoute as SearchScreenRoute

/**
 * Recherche, over the screen it came from (Home from the rail, or a section), which Back finds as it was;
 * a result leads where it does in the grids: a sheet, or the channel playing.
 */
internal fun EntryProviderScope<NavKey>.searchEntries(open: (NavKey) -> Unit) {
    entry<SearchRoute>(metadata = SheetOver.page) { route ->
        SearchScreenRoute(route.tab, onOpen = { open(it.destination()) })
    }
}

internal fun SearchItem.destination(): NavKey =
    when (kind) {
        SearchKind.MOVIE -> MovieSheetRoute(id)
        SearchKind.SERIES -> SeriesSheetRoute(id)
        SearchKind.CHANNEL -> channelPlayer(id)
    }
