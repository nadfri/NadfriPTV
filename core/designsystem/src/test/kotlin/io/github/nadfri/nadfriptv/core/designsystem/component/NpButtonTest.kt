package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpButtonTest {
    @get:Rule
    val compose = createComposeRule()

    private val clicks = mutableListOf<String>()

    private fun setButtons() {
        compose.setContent {
            NpTheme {
                Row {
                    NpButton(text = "Lire", onClick = { clicks += "Lire" }, style = NpButtonStyle.Primary)
                    NpButton(text = "Ma liste", onClick = { clicks += "Ma liste" })
                }
            }
        }
    }

    @Test
    fun okOnTheRemoteClicksTheFocusedButtonOnce() {
        setButtons()
        compose.onNodeWithText("Lire").requestFocus()

        compose.pressRemote(Key.DirectionCenter)

        assertThat(clicks).containsExactly("Lire")
    }

    @Test
    fun rightArrowMovesTheFocusToTheNextButton() {
        setButtons()
        compose.onNodeWithText("Lire").requestFocus()

        compose.pressRemote(Key.DirectionRight)
        compose.pressRemote(Key.Enter)

        compose.onNodeWithText("Ma liste").assertIsFocused()
        assertThat(clicks).containsExactly("Ma liste")
    }
}
