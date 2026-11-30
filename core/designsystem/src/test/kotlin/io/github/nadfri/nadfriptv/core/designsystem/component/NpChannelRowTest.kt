package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class NpChannelRowTest {
    @get:Rule
    val compose = createComposeRule()

    private val presses = mutableListOf<String>()

    private fun show(favorite: Boolean = false) {
        compose.setContent {
            NpTheme {
                NpChannelRow(
                    "Canal Un",
                    onClick = { presses += "play" },
                    favorite = favorite,
                    onLongClick = { presses += "favorite" },
                )
            }
        }
        compose.onNodeWithText("Canal Un").requestFocus()
    }

    @Test
    fun `a short press on OK plays the channel`() {
        show()
        compose.pressRemote(Key.DirectionCenter)
        assertThat(presses).containsExactly("play")
    }

    @Test
    fun `holding OK keeps the channel, once, and plays nothing`() {
        show()
        compose.onRoot().performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(HOLD_MS)
            keyUp(Key.DirectionCenter)
        }
        assertThat(presses).containsExactly("favorite")
    }

    @Test
    fun `a kept channel wears a heart`() {
        show(favorite = true)
        compose.onNodeWithTag(NP_FAVORITE_TAG, useUnmergedTree = true).assertExists()
    }

    private companion object {
        const val HOLD_MS = 1_000L
    }
}
