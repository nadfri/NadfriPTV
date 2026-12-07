package io.github.nadfri.nadfriptv.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TabResetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val backStack = mutableStateListOf<NavKey>(HomeRoute)
    private lateinit var tabs: TabReset

    /** Home and Films as long lists, under the decorators the app uses. */
    private fun show() {
        compose.setContent {
            tabs = TabReset.remember()
            val entries =
                remember {
                    entryProvider<NavKey> {
                        entry<HomeRoute> { Rows("Accueil") }
                        entry<MoviesRoute> { Rows("Films") }
                    }
                }
            NpTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeAt(backStack.lastIndex) },
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                            remember(tabs) { tabs.decorator() },
                        ),
                    entryProvider = entries,
                )
            }
        }
    }

    @Composable
    private fun Rows(screen: String) {
        LazyColumn(Modifier.testTag(screen)) {
            items(ROWS) { BasicText("$screen $it") }
        }
    }

    private fun scrollDown(screen: String) {
        compose.onNodeWithTag(screen).performScrollToIndex(ROWS - 1)
        compose.onNodeWithText("$screen ${ROWS - 1}").assertIsDisplayed()
    }

    private fun open(tab: MainTab) {
        compose.runOnIdle { tabs.open(backStack, tab) }
        compose.waitForIdle()
    }

    private fun back() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun homePickedInTheRailOpensAtItsTopAfterAnotherTab() {
        show()
        scrollDown("Accueil")

        open(MainTab.MOVIES)
        compose.onNodeWithText("Films 0").assertIsDisplayed()
        open(MainTab.HOME)

        compose.onNodeWithText("Accueil 0").assertIsDisplayed()
    }

    @Test
    fun theTabPickedAgainInTheRailGoesBackToItsTop() {
        show()
        open(MainTab.MOVIES)
        scrollDown("Films")

        open(MainTab.MOVIES)

        compose.onNodeWithText("Films 0").assertIsDisplayed()
    }

    @Test
    fun backFromATabFindsHomeWhereItWasLeft() {
        show()
        scrollDown("Accueil")

        open(MainTab.MOVIES)
        back()

        compose.onNodeWithText("Accueil ${ROWS - 1}").assertIsDisplayed()
    }

    private companion object {
        const val ROWS = 60
    }
}
