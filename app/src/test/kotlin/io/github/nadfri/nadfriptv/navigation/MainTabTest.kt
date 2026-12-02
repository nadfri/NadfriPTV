package io.github.nadfri.nadfriptv.navigation

import com.google.common.truth.Truth.assertThat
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
    fun `the rail follows the spec order and screens opened from cards have no tab`() {
        assertThat(MainTab.entries.map { it.name })
            .containsExactly("SEARCH", "HOME", "LIVE", "GUIDE", "MOVIES", "SERIES", "MY_LIST", "SETTINGS")
            .inOrder()
        assertThat(MainTab.of(GuideRoute)).isEqualTo(MainTab.GUIDE)
        assertThat(MainTab.of(PlayerRoute(PlayKind.MOVIE, 1))).isNull()
        assertThat(MainTab.of(MovieSheetRoute(1))).isNull()
    }

    @Test
    fun `voir tout keeps the rail on home`() {
        assertThat(MainTab.of(SeeAllRoute(TitleRanking.TOP_RATED))).isEqualTo(MainTab.HOME)
    }
}
