package io.github.nadfri.nadfriptv.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.R
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons

/** Entries of the navigation rail (SPEC-UX § 1), in their order. */
enum class MainTab(
    @param:StringRes val label: Int,
    val route: NavKey,
) {
    SEARCH(R.string.tab_search, SearchRoute()),
    HOME(R.string.tab_home, HomeRoute),
    LIVE(R.string.tab_live, LiveRoute),
    GUIDE(R.string.tab_guide, GuideRoute),
    MOVIES(R.string.tab_movies, MoviesRoute),
    SERIES(R.string.tab_series, SeriesRoute),
    MY_LIST(R.string.tab_my_list, MyListRoute),
    SETTINGS(R.string.tab_settings, ComingSoonRoute(Upcoming.SETTINGS)),
    ;

    val icon: ImageVector
        get() =
            when (this) {
                SEARCH -> NpIcons.Search
                HOME -> NpIcons.Home
                LIVE -> NpIcons.Live
                GUIDE -> NpIcons.Guide
                MOVIES -> NpIcons.Movies
                SERIES -> NpIcons.Series
                MY_LIST -> NpIcons.Heart
                SETTINGS -> NpIcons.Settings
            }

    /** Home stays under every other tab, so Back from a tab returns Home, and Back from Home leaves. */
    val backStack: List<NavKey> get() = if (this == HOME) listOf(HomeRoute) else listOf(HomeRoute, route)

    companion object {
        /** A detail page keeps the tab it was opened from, even through nested sheets. */
        fun of(backStack: List<NavKey>): MainTab? {
            val route = backStack.lastOrNull { !it.isVodSheet }
            return when (route) {
                is SeeAllRoute -> HOME
                // Opened from a section too, the search is the magnifier's page.
                is SearchRoute -> SEARCH
                else -> entries.firstOrNull { it.route == route }
            }
        }
    }
}
