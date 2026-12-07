package io.github.nadfri.nadfriptv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.feature.movies.sheet.MovieSheetActions
import io.github.nadfri.nadfriptv.feature.movies.sheet.MovieSheetScreen
import io.github.nadfri.nadfriptv.feature.movies.sheet.MovieSheetUiState
import io.github.nadfri.nadfriptv.feature.series.sheet.SeriesSheetActions
import io.github.nadfri.nadfriptv.feature.series.sheet.SeriesSheetScreen
import io.github.nadfri.nadfriptv.feature.series.sheet.SeriesSheetUiState
import io.github.nadfri.nadfriptv.ui.ComingSoonScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainShellTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aMovieSheetLetsTheUserSwitchTabs() {
        assertRailNavigation(listOf(HomeRoute, MoviesRoute, MovieSheetRoute(1)), "Films", MainTab.SERIES) {
            MovieSheetScreen(MovieSheetUiState(loading = false, title = "Un film"), MovieSheetActions())
        }
    }

    @Test
    fun aSeriesSheetOpenedFromHomeKeepsTheHomeTab() {
        assertRailNavigation(listOf(HomeRoute, SeriesSheetRoute(2)), "Accueil", MainTab.LIVE) {
            SeriesSheetScreen(SeriesSheetUiState(loading = false, title = "Une série"), SeriesSheetActions())
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun assertRailNavigation(
        backStack: List<NavKey>,
        origin: String,
        next: MainTab,
        sheet: @Composable () -> Unit,
    ) {
        var opened: MainTab? = null
        compose.setContent { NpTheme { MainShell(backStack, onSelect = { opened = it }, content = sheet) } }

        compose.onNodeWithContentDescription(origin).assertIsDisplayed()
        compose.onNodeWithText("Retour").requestFocus()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        compose.onNodeWithContentDescription(origin).assertIsFocused()
        compose.onRoot().performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionCenter)
        }

        assertThat(opened).isEqualTo(next)
    }

    @Test
    fun aScreenOutsideTheTabsHasNoRail() {
        compose.setContent {
            NpTheme {
                MainShell(
                    backStack = listOf(HomeRoute, PlayerRoute(PlayKind.MOVIE, 1)),
                    onSelect = {},
                ) { ComingSoonScreen(Upcoming.SETTINGS) }
            }
        }

        compose.onNodeWithText("Bientôt disponible").assertExists()
        compose.onNodeWithContentDescription("Accueil").assertDoesNotExist()
    }
}
