package io.github.nadfri.nadfriptv.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.feature.favorites.MyListTarget
import io.github.nadfri.nadfriptv.feature.favorites.MyListRoute as MyListScreenRoute
import io.github.nadfri.nadfriptv.feature.movies.MoviesRoute as MoviesScreenRoute
import io.github.nadfri.nadfriptv.feature.movies.sheet.MovieSheetRoute as MovieSheetScreenRoute
import io.github.nadfri.nadfriptv.feature.series.SeriesRoute as SeriesScreenRoute
import io.github.nadfri.nadfriptv.feature.series.sheet.SeriesSheetRoute as SeriesSheetScreenRoute

/** Films, Séries and Ma liste with the rail; the sheets they open, full screen. */
internal fun EntryProviderScope<NavKey>.vodEntries(
    openTab: (MainTab) -> Unit,
    open: (NavKey) -> Unit,
) {
    entry<MoviesRoute> {
        MainShell(MainTab.MOVIES, openTab) { MoviesScreenRoute(onOpen = { open(MovieSheetRoute(it)) }) }
    }
    entry<SeriesRoute> {
        MainShell(MainTab.SERIES, openTab) { SeriesScreenRoute(onOpen = { open(SeriesSheetRoute(it)) }) }
    }
    entry<MyListRoute> {
        MainShell(MainTab.MY_LIST, openTab) {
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
    }
    entry<MovieSheetRoute> { route ->
        MovieSheetScreenRoute(
            route.movieId,
            onPlay = { id, fromStart -> open(PlayerRoute(PlayKind.MOVIE, id, start = startOf(fromStart))) },
            onPlayWith = { open(PlayerRoute(PlayKind.MOVIE, it, start = PlayStart.CHOOSE)) },
            onOpenMovie = { open(MovieSheetRoute(it)) },
        )
    }
    entry<SeriesSheetRoute> { route ->
        SeriesSheetScreenRoute(
            route.seriesId,
            onPlay = { episodeId, start -> open(PlayerRoute(PlayKind.EPISODE, episodeId, route.seriesId, start)) },
        )
    }
}
