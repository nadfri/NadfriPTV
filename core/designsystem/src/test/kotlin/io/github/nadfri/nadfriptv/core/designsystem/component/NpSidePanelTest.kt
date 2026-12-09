package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpSidePanelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aRowGoneWithTheFocusLeavesItInThePanel() {
        // Bug seen on the TV: the focused row of the languages vanished, the focus fell on the screen behind.
        var rows by mutableStateOf(listOf("Arabe", "Français", "Sans langue"))
        compose.setContent {
            NpTheme {
                Box(Modifier.fillMaxSize()) {
                    NpSmallButton("Derrière", onClick = {})
                    NpSidePanel(visible = true, title = "Langues") {
                        rows.forEach { row -> key(row) { NpCheckRow(row, checked = false, onToggle = {}) } }
                    }
                }
            }
        }
        compose.onNodeWithText("Sans langue").requestFocus()
        compose.onNodeWithText("Sans langue").assertIsFocused()

        rows = listOf("Arabe", "Français")
        compose.waitForIdle()

        compose.onNodeWithText("Derrière").assertIsNotFocused()
        compose.onNodeWithText("Arabe").assertIsFocused()
    }
}
