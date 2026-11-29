package io.github.nadfri.nadfriptv.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Smoke test proving the Compose + Robolectric test stack works; replaced along with the screen. */
@RunWith(RobolectricTestRunner::class)
class PlaceholderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsAppNameAndTagline() {
        compose.setContent { NpTheme { PlaceholderScreen() } }

        compose.onNodeWithText("NadfriPTV").assertIsDisplayed()
        compose.onNodeWithText("Lecteur IPTV — en construction").assertIsDisplayed()
    }
}
