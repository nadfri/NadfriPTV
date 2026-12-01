package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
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
    fun railShowsOnlyItsIconsWhileTheContentHasTheFocus() {
        setRailAndContent()
        compose.onNodeWithText("Contenu").requestFocus()

        val width =
            compose
                .onNodeWithContentDescription("TV en direct")
                .fetchSemanticsNode()
                .size.width
        assertThat(with(compose.density) { width.toDp() }).isEqualTo(NpDimens.NavItemHeight)
    }

    @Test
    fun enteringTheRailLandsOnTheCurrentDestination() {
        setRailAndContent()
        compose.onNodeWithText("Contenu").requestFocus()

        compose.pressRemote(Key.DirectionLeft)

        compose.onNodeWithContentDescription("TV en direct").assertIsFocused().assertIsSelected()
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

    @Test
    fun okClosesTheRailAtOnceThoughItKeepsTheFocusUntilTheNewScreenTakesIt() {
        val open = mutableListOf<Boolean>()
        compose.setContent {
            NpTheme {
                var selected by remember { mutableStateOf("live") }
                Row {
                    NpNavRail(items, selected, { selected = it.id }, "NadfriPTV", onOpenChange = { open += it })
                    NpButton(text = "Contenu", onClick = {})
                }
            }
        }
        compose.onNodeWithText("Contenu").requestFocus()

        compose.pressRemote(Key.DirectionLeft)
        compose.pressRemote(Key.DirectionDown)
        compose.pressRemote(Key.DirectionCenter)

        assertThat(open).containsExactly(true, false).inOrder()
        compose.onNodeWithContentDescription("Films").assertIsFocused()

        compose.pressRemote(Key.DirectionUp)
        assertThat(open.last()).isTrue()
    }

    @Test
    fun enteringAgainLandsOnTheCurrentDestinationEvenAfterMovingWithoutOk() {
        setRailAndContent()
        compose.onNodeWithText("Contenu").requestFocus()

        compose.pressRemote(Key.DirectionLeft)
        compose.pressRemote(Key.DirectionDown)
        compose.pressRemote(Key.DirectionRight)
        compose.pressRemote(Key.DirectionLeft)

        compose.onNodeWithContentDescription("TV en direct").assertIsFocused()
    }

    @Test
    fun noLetterOfTheLabelsShowsBesideTheIconsOfTheClosedRail() {
        setRailAndContent()
        compose.onNodeWithText("Contenu").requestFocus()
        compose.waitForIdle()

        val item = compose.onNodeWithContentDescription("Accueil").fetchSemanticsNode().boundsInRoot
        val image = compose.onRoot().captureToImage().toPixelMap()
        // Right of the icon (8 + 16 dp) up to the edge of the item: only the item's background.
        val from = item.left.toInt() + with(compose.density) { 26.dp.roundToPx() }
        val colors =
            (from until item.right.toInt()).flatMap { x ->
                (item.top.toInt() until item.bottom.toInt()).map { y -> image[x, y] }
            }
        assertThat(colors.toSet()).hasSize(1)
    }
}
