package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerOverlay
import io.github.nadfri.nadfriptv.feature.player.PlayerTestFixture.Companion.VLC
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayerChooserTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<PlayerEvent>()

    private fun show() {
        compose.setContent {
            NpTheme { PlayerChooser(PlayerOverlay.Chooser(listOf(VLC), null, 47_000), "Film", { events += it }) }
        }
    }

    /** Focuses [label] and presses OK on the remote. */
    @OptIn(ExperimentalTestApi::class)
    private fun press(label: String) {
        compose.onNodeWithText(label).requestFocus()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
    }

    @Test
    fun `a player picked without touching the switch is not made the default`() {
        show()

        press("VLC")

        assertThat(events).containsExactly(PlayerEvent.ChoosePlayer(VLC, always = false))
    }

    @Test
    fun `the switch turned on makes the picked player the default`() {
        show()

        press("Toujours utiliser ce lecteur")
        press("VLC")

        assertThat(events).containsExactly(PlayerEvent.ChoosePlayer(VLC, always = true))
    }
}
