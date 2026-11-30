package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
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
class NpFocusBackdropTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the backdrop follows the focused card`() {
        val backdrop = NpBackdropState()
        compose.setContent {
            NpTheme {
                NpFocusBackdrop(backdrop)
                Row {
                    NpCard("Un", {}, Modifier.npBackdropSource(backdrop, "http://img.test/1.jpg"))
                    NpCard("Deux", {}, Modifier.npBackdropSource(backdrop, "http://img.test/2.jpg"))
                }
            }
        }
        compose.onNodeWithText("Un").requestFocus()
        assertThat(backdrop.url).isEqualTo("http://img.test/1.jpg")

        compose.pressRemote(Key.DirectionRight)
        assertThat(backdrop.url).isEqualTo("http://img.test/2.jpg")
    }
}
