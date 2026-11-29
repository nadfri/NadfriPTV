package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpNavRailTest {
    @get:Rule
    val compose = createComposeRule()

    private val items =
        listOf(
            NpNavItem("home", "Accueil", NpIcons.Home),
            NpNavItem("live", "TV en direct", NpIcons.Live),
            NpNavItem("movies", "Films", NpIcons.Movies),
        )

    private fun setRailAndContent() {
        compose.setContent {
            NpTheme {
                var selected by remember { mutableStateOf("live") }
                Row {
                    NpNavRail(
                        items = items,
                        selectedId = selected,
                        onSelect = { selected = it.id },
                        appName = "NadfriPTV",
                    )
                    NpButton(text = "Contenu", onClick = {})
                }
            }
        }
    }

    @Test
    fun railShowsOnlyIconsWhileTheContentHasTheFocus() {
        setRailAndContent()
        compose.onNodeWithText("Contenu").requestFocus()

        compose.onNodeWithText("TV en direct").assertDoesNotExist()
    }

    @Test
    fun enteringTheRailLandsOnTheCurrentDestinationAndShowsLabels() {
        setRailAndContent()
        compose.onNodeWithText("Contenu").requestFocus()

        compose.pressRemote(Key.DirectionLeft)

        compose.onNodeWithContentDescription("TV en direct").assertIsFocused().assertIsSelected()
        compose.onNodeWithText("Accueil", useUnmergedTree = true).assertExists()
    }

    @Test
    fun okOnAnotherItemSelectsIt() {
        setRailAndContent()
        compose.onNodeWithText("Contenu").requestFocus()

        compose.pressRemote(Key.DirectionLeft)
        compose.pressRemote(Key.DirectionDown)
        compose.pressRemote(Key.DirectionCenter)

        compose.onNodeWithContentDescription("Films").assertIsSelected()
    }
}
