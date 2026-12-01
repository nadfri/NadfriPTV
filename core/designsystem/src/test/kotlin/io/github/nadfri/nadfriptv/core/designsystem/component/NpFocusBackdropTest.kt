package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    @Test
    fun `screens under a host share one backdrop, kept from one screen to the next`() {
        var screen by mutableStateOf("home")
        val seen = mutableListOf<NpBackdropState>()
        compose.setContent {
            NpTheme {
                NpBackdropHost {
                    when (screen) {
                        "home", "movies" -> {
                            val backdrop = rememberNpBackdropState()
                            SideEffect { seen += backdrop }
                            NpFocusBackdrop(backdrop)
                        }
                        else -> Unit
                    }
                }
            }
        }
        val shared = seen.last()
        shared.url = "http://img.test/home.jpg"

        screen = "movies"
        compose.waitForIdle()

        assertThat(seen.last()).isSameInstanceAs(shared)
        assertThat(shared.url).isEqualTo("http://img.test/home.jpg")
        assertThat(shared.users).isEqualTo(1)

        screen = "live"
        compose.waitForIdle()
        assertThat(shared.users).isEqualTo(0)
    }
}
