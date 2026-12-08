package io.github.nadfri.nadfriptv.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.core.model.SearchTab
import io.github.nadfri.nadfriptv.feature.favorites.MyListTarget
import io.github.nadfri.nadfriptv.feature.favorites.MyListRoute as MyListScreenRoute
import io.github.nadfri.nadfriptv.feature.movies.MoviesRoute as MoviesScreenRoute
import io.github.nadfri.nadfriptv.feature.movies.sheet.MovieSheetRoute as MovieSheetScreenRoute
import io.github.nadfri.nadfriptv.feature.series.SeriesRoute as SeriesScreenRoute
import io.github.nadfri.nadfriptv.feature.series.sheet.SeriesSheetRoute as SeriesSheetScreenRoute

/** Films, Séries and Favoris (shown with the rail); the sheets they open, full screen over them. */
internal fun EntryProviderScope<NavKey>.vodEntries(open: (NavKey) -> Unit) {
    entry<MoviesRoute> {
        MoviesScreenRoute(onOpen = { open(MovieSheetRoute(it)) }, onSearch = { open(SearchRoute(SearchTab.MOVIES)) })
    }
    entry<SeriesRoute> {
        SeriesScreenRoute(onOpen = { open(SeriesSheetRoute(it)) }, onSearch = { open(SearchRoute(SearchTab.SERIES)) })
    }
    entry<MyListRoute> {
        MyListScreenRoute(
            onOpen = { target ->
                when (target) {
                    is MyListTarget.Movie -> open(MovieSheetRoute(target.id))
                    is MyListTarget.Series -> open(SeriesSheetRoute(target.id))
                    is MyListTarget.Channel -> open(channelPlayer(target.id))
                }
            },
        )
    }
    entry<MovieSheetRoute>(metadata = SheetOver.metadata) { route ->
        MovieSheetScreenRoute(
            route.movieId,
            onPlay = { id, fromStart -> open(PlayerRoute(PlayKind.MOVIE, id, start = startOf(fromStart))) },
            onOpenMovie = { open(MovieSheetRoute(it)) },
        )
    }
    entry<SeriesSheetRoute>(metadata = SheetOver.metadata) { route ->
        SeriesSheetScreenRoute(
            route.seriesId,
            onPlay = { episodeId, start -> open(PlayerRoute(PlayKind.EPISODE, episodeId, route.seriesId, start)) },
        )
    }
}
