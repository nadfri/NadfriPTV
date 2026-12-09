package io.github.nadfri.nadfriptv.navigation

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.SearchTab
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import org.junit.Test

class MainTabTest {
    @Test
    fun `back from any tab returns home, back from home leaves`() {
        assertThat(MainTab.HOME.backStack).containsExactly(HomeRoute)
        assertThat(MainTab.LIVE.backStack).containsExactly(HomeRoute, LiveRoute).inOrder()
        assertThat(MainTab.MOVIES.backStack).containsExactly(HomeRoute, MoviesRoute).inOrder()
    }

    @Test
    fun `the rail follows the spec order`() {
        assertThat(MainTab.entries.map { it.name })
            .containsExactly("SEARCH", "HOME", "LIVE", "GUIDE", "MOVIES", "SERIES", "MY_LIST", "SETTINGS")
            .inOrder()
        assertThat(MainTab.of(listOf(HomeRoute, GuideRoute))).isEqualTo(MainTab.GUIDE)
    }

    @Test
    fun `voir tout keeps the rail on home`() {
        assertThat(MainTab.of(listOf(HomeRoute, SeeAllRoute(TitleRanking.TOP_RATED)))).isEqualTo(MainTab.HOME)
    }

    @Test
    fun `the search keeps the magnifier lit, opened from the rail or from a section`() {
        assertThat(MainTab.of(MainTab.SEARCH.backStack)).isEqualTo(MainTab.SEARCH)
        assertThat(MainTab.of(listOf(HomeRoute, MoviesRoute, SearchRoute(SearchTab.MOVIES)))).isEqualTo(MainTab.SEARCH)
    }
}
