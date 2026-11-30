package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class NpConfirmDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private val answers = mutableListOf<String>()

    private fun show() {
        compose.setContent {
            NpTheme {
                NpConfirmDialog(
                    title = "Quitter NadfriPTV ?",
                    confirmText = "Quitter",
                    dismissText = "Rester",
                    onConfirm = { answers += "quit" },
                    onDismiss = { answers += "stay" },
                )
            }
        }
    }

    private fun press(key: Key) = compose.onNodeWithText("Rester").performKeyInput { pressKey(key) }

    @Test
    fun `the safe answer holds the focus, so OK out of habit stays`() {
        show()
        compose.onNodeWithText("Rester").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(answers).containsExactly("stay")
    }

    @Test
    fun `confirming takes a step to the right first`() {
        show()
        press(Key.DirectionRight)
        compose.onNodeWithText("Quitter").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(answers).containsExactly("quit")
    }
}
