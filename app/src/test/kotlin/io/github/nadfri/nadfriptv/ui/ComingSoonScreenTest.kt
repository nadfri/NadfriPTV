package io.github.nadfri.nadfriptv.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.navigation.Upcoming
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ComingSoonScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun namesThePlaceAndSaysItIsComing() {
        compose.setContent { NpTheme { ComingSoonScreen(Upcoming.SETTINGS) } }

        compose.onNodeWithText("Paramètres").assertIsDisplayed()
        compose.onNodeWithText("Bientôt disponible").assertIsDisplayed()
    }
}
