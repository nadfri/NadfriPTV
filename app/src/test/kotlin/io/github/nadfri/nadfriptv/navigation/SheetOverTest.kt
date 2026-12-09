package io.github.nadfri.nadfriptv.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SheetOverTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private data class Screen(val name: String)

    private data class Sheet(val name: String)

    /** The search: a page over a screen, which stays built under the sheets it opens. */
    private data class Page(val name: String)

    /** The player: it opens over the screen or sheet it came from, as the app's does. */
    private data class Player(val name: String)

    private val backStack = mutableStateListOf<Any>(Screen("Accueil"), Screen("Films"))

    /** How many times each screen or sheet was built. */
    private val builds = mutableMapOf<String, Int>()

    /** What a sheet reads, like the position saved by the player. */
    private val saved = MutableStateFlow("Lecture")

    /** Read as a ViewModel's state is: only while the sheet's lifecycle is started. */
    private val savedWhileStarted = saved.map { it }

    @Composable
    private fun Built(name: String) {
        DisposableEffect(name) {
            builds[name] = (builds[name] ?: 0) + 1
            onDispose {}
        }
    }

    /** A screen, a sheet and the player, as the app declares them. */
    private fun entries() =
        entryProvider<Any> {
            entry<Screen> { screen ->
                Built(screen.name)
                Column {
                    NpButton("Affiche 1", onClick = {})
                    NpButton("Affiche 2", onClick = { backStack += Sheet("Fiche") })
                }
            }
            entry<Sheet>(metadata = SheetOver.metadata) { sheet ->
                Built(sheet.name)
                val label by savedWhileStarted.collectAsStateWithLifecycle("…")
                Column {
                    NpButton("$label ${sheet.name}", onClick = {})
                    NpButton("Même veine ${sheet.name}", onClick = { backStack += Sheet("Autre") })
                    NpButton("Lire ${sheet.name}", onClick = { backStack += Player(sheet.name) })
                }
            }
            entry<Page>(metadata = SheetOver.page) { page ->
                Built(page.name)
                Column {
                    NpButton("Résultat 1", onClick = {})
                    NpButton("Résultat 2", onClick = { backStack += Sheet("Fiche") })
                }
            }
            entry<Player>(metadata = SheetOver.metadata) { player ->
                NpButton("Quitter ${player.name}", onClick = { backStack.removeAt(backStack.lastIndex) })
            }
        }

    private fun show() {
        compose.setContent {
            val entries = remember { entries() }
            NpTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeAt(backStack.lastIndex) },
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                            SheetOver.decorator { backStack.lastOrNull()?.let(entries)?.contentKey },
                        ),
                    sceneStrategies = listOf(SheetOver.strategy()),
                    transitionSpec = ScreenChange.forward(),
                    popTransitionSpec = ScreenChange.forward(),
                    entryProvider = entries,
                )
            }
        }
    }

    private fun open(sheet: String) {
        compose.runOnIdle { backStack += Sheet(sheet) }
        compose.onNodeWithText("Lecture $sheet").requestFocus()
    }

    private fun back() {
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun theScreenStaysBuiltUnderTheSheetAndBackFindsItWithItsFocus() {
        show()
        compose.onNodeWithText("Affiche 2").requestFocus()

        open("Fiche")
        compose.onNodeWithText("Affiche 2").assertIsNotDisplayed()
        back()

        assertThat(backStack).containsExactly(Screen("Accueil"), Screen("Films")).inOrder()
        compose.onNodeWithText("Affiche 2").assertIsDisplayed().assertIsFocused()
        assertThat(builds["Films"]).isEqualTo(1)
    }

    @Test
    fun `a sheet the player came back to from another app shows what the player saved`() {
        show()
        open("Fiche")
        compose.runOnIdle { backStack += Player("Fiche") }
        compose.waitForIdle()
        // The other app (VLC) covers this one, then gives it back.
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        compose.runOnIdle {
            saved.value = "Reprendre"
            backStack.removeAt(backStack.lastIndex)
        }
        compose.waitForIdle()

        compose.onNodeWithText("Reprendre Fiche").assertIsDisplayed()
    }

    @Test
    fun `back from a sheet the player came back to goes to the screen under it, not further`() {
        show()
        compose.onNodeWithText("Affiche 2").requestFocus()
        open("Fiche")
        compose.runOnIdle { backStack += Player("Fiche") }
        compose.waitForIdle()
        compose.runOnIdle { backStack.removeAt(backStack.lastIndex) }
        compose.waitForIdle()
        compose.onNodeWithText("Lecture Fiche").assertIsDisplayed()

        back()

        assertThat(backStack).containsExactly(Screen("Accueil"), Screen("Films")).inOrder()
    }

    @Test
    fun `back from a sheet over the first screen, after the player, goes to that screen`() {
        backStack.removeAt(backStack.lastIndex)
        show()
        open("Fiche")
        compose.runOnIdle { backStack += Player("Fiche") }
        compose.waitForIdle()
        compose.runOnIdle {
            saved.value = "Reprendre"
            backStack.removeAt(backStack.lastIndex)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Reprendre Fiche").assertIsDisplayed()

        back()

        assertThat(backStack).containsExactly(Screen("Accueil"))
        assertThat(compose.activity.isFinishing).isFalse()
    }

    @Test
    fun `the screen under the sheet stays built while the player plays`() {
        show()
        compose.onNodeWithText("Affiche 2").requestFocus()
        open("Fiche")
        compose.runOnIdle { backStack += Player("Fiche") }
        compose.waitForIdle()
        compose.onNodeWithText("Quitter Fiche").assertIsDisplayed()

        back()
        back()

        compose.onNodeWithText("Affiche 2").assertIsDisplayed().assertIsFocused()
        assertThat(builds["Films"]).isEqualTo(1)
    }

    @Test
    fun aSheetFromASheetGoesBackOneStepAtATime() {
        show()
        compose.onNodeWithText("Affiche 2").requestFocus()
        open("Fiche")
        open("Autre")

        back()
        compose.onNodeWithText("Lecture Fiche").assertIsDisplayed()
        assertThat(backStack).containsExactly(Screen("Accueil"), Screen("Films"), Sheet("Fiche")).inOrder()
        back()

        compose.onNodeWithText("Affiche 2").assertIsDisplayed().assertIsFocused()
        assertThat(builds["Films"]).isEqualTo(1)
    }

    @Test
    fun `a page and its sheet keep the screen and the page built, and Back finds each with its focus`() {
        show()
        compose.onNodeWithText("Affiche 2").requestFocus()
        compose.runOnIdle { backStack += Page("Recherche") }
        compose.onNodeWithText("Résultat 2").requestFocus()
        open("Fiche")

        back()
        compose.onNodeWithText("Résultat 2").assertIsDisplayed().assertIsFocused()
        back()

        compose.onNodeWithText("Affiche 2").assertIsDisplayed().assertIsFocused()
        assertThat(builds["Films"]).isEqualTo(1)
        assertThat(builds["Recherche"]).isEqualTo(1)
    }
}
