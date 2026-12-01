package io.github.nadfri.nadfriptv.navigation

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.ui.ComingSoonScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainShellTest {
    @get:Rule
    val compose = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun theRailOpensAnotherTab() {
        var opened: MainTab? = null
        compose.setContent {
            NpTheme { MainShell(MainTab.HOME, onSelect = { opened = it }) { ComingSoonScreen(Upcoming.SETTINGS) } }
        }
        compose.onNodeWithText("Bientôt disponible").assertExists()

        // Entering the rail lands on the current tab; one step down is the next one.
        compose.onNodeWithContentDescription("Accueil").requestFocus()
        compose.onRoot().performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionCenter)
        }

        assertThat(opened).isEqualTo(MainTab.LIVE)
    }

    @Test
    fun aScreenOutsideTheTabsHasNoRail() {
        compose.setContent {
            NpTheme {
                MainShell(
                    selected = null,
                    onSelect = {},
                ) { ComingSoonScreen(Upcoming.SETTINGS) }
            }
        }

        compose.onNodeWithText("Bientôt disponible").assertExists()
        compose.onNodeWithContentDescription("Accueil").assertDoesNotExist()
    }
}
