package io.github.nadfri.nadfriptv.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.component.NpButton
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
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

    private val backStack = mutableStateListOf<Any>(Screen("Films"))

    /** How many times each screen or sheet was built. */
    private val builds = mutableMapOf<String, Int>()

    @Composable
    private fun Built(name: String) {
        DisposableEffect(name) {
            builds[name] = (builds[name] ?: 0) + 1
            onDispose {}
        }
    }

    private fun show() {
        compose.setContent {
            val entries =
                remember {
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
                            Column {
                                NpButton("Lecture ${sheet.name}", onClick = {})
                                NpButton("Même veine ${sheet.name}", onClick = { backStack += Sheet("Autre") })
                            }
                        }
                    }
                }
            NpTheme {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeAt(backStack.lastIndex) },
                    entryDecorators = listOf(SheetOver.decorator { backStack.lastOrNull()?.let(entries)?.contentKey }),
                    sceneStrategies = listOf(SheetOver.strategy()),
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

        assertThat(backStack).containsExactly(Screen("Films"))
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
        assertThat(backStack).containsExactly(Screen("Films"), Sheet("Fiche")).inOrder()
        back()

        compose.onNodeWithText("Affiche 2").assertIsDisplayed().assertIsFocused()
        assertThat(builds["Films"]).isEqualTo(1)
    }
}
