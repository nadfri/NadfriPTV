package io.github.nadfri.nadfriptv.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.tv.material3.Text
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScreenChangeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theNextScreenReplacesThePreviousOneWithinAFewFrames() {
        val backStack = mutableStateListOf("Accueil")
        compose.setContent {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeAt(backStack.lastIndex) },
                transitionSpec = ScreenChange.forward(),
                popTransitionSpec = ScreenChange.forward(),
                predictivePopTransitionSpec = ScreenChange.back(),
                entryProvider = { key -> NavEntry(key) { Text(key) } },
            )
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false

        compose.runOnUiThread { backStack[0] = "Direct" }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(FEW_FRAMES_MS)

        // With the default crossfade both would still be drawn for 700 ms.
        compose.onNodeWithText("Accueil").assertDoesNotExist()
        compose.onNodeWithText("Direct").assertExists()
    }

    private companion object {
        const val FEW_FRAMES_MS = 100L
    }
}
