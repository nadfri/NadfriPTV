package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpNavigationScaffoldTest {
    @get:Rule
    val compose = createComposeRule()

    private val items = listOf(NpNavItem("home", "Accueil", NpIcons.Home), NpNavItem("movies", "Films", NpIcons.Movies))

    /** Brightness (0–1) of the content at [x] from the left edge. */
    private fun brightnessAt(x: Dp): Float {
        val image = compose.onRoot().captureToImage().toPixelMap()
        return image[with(compose.density) { x.roundToPx() }, image.height / 2].red
    }

    private fun widthOf(description: String): Dp =
        with(compose.density) {
            compose
                .onNodeWithContentDescription(description)
                .fetchSemanticsNode()
                .size.width
                .toDp()
        }

    private fun setScaffold(selectedId: String? = "home", reducedMotion: Boolean = true) {
        compose.setContent {
            NpTheme(NpThemeSettings(reducedMotion = reducedMotion)) {
                NpNavigationScaffold(items, selectedId = selectedId, onSelect = {}, appName = "NadfriPTV") {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        Column {
                            NpButton(text = "Haut", onClick = {})
                            NpButton(text = "Bas", onClick = {})
                        }
                    }
                }
            }
        }
    }

    @Test
    fun theRailOpensOverTheContentWithoutMovingIt() {
        setScaffold()
        compose.onNodeWithText("Bas").requestFocus()
        val before = compose.onNodeWithText("Bas").fetchSemanticsNode().boundsInRoot
        assertThat(brightnessAt(NpDimens.NavRailExpanded + 16.dp)).isGreaterThan(0.9f)

        compose.pressRemote(Key.DirectionLeft)
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Accueil").assertIsFocused()
        assertThat(compose.onNodeWithText("Bas").fetchSemanticsNode().boundsInRoot).isEqualTo(before)
        // Dimmed: text cut by the open rail must not look like a layout bug.
        assertThat(brightnessAt(NpDimens.NavRailExpanded + 16.dp)).isLessThan(0.6f)
    }

    @Test
    fun rightClosesTheRailAndGoesBackWhereTheFocusWas() {
        setScaffold()
        compose.onNodeWithText("Bas").requestFocus()

        compose.pressRemote(Key.DirectionLeft)
        compose.pressRemote(Key.DirectionRight)
        compose.waitForIdle()

        compose.onNodeWithText("Bas").assertIsFocused()
        assertThat(widthOf("Accueil")).isEqualTo(NpDimens.NavItemHeight)
        assertThat(brightnessAt(NpDimens.NavRailExpanded + 16.dp)).isGreaterThan(0.9f)
    }

    @Test
    fun aListThatRemembersItsFocusGetsBackTheSameCard() {
        compose.setContent {
            NpTheme(NpThemeSettings(reducedMotion = true)) {
                NpNavigationScaffold(items, selectedId = "home", onSelect = {}, appName = "NadfriPTV") {
                    // As the screens' lists: rows of cards in a LazyColumn that remembers its focus.
                    LazyColumn(Modifier.focusRestorer()) {
                        items(3) { row ->
                            Row { repeat(3) { NpButton(text = "Carte $row-$it", onClick = {}) } }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Carte 2-0").requestFocus()

        compose.pressRemote(Key.DirectionLeft)
        compose.pressRemote(Key.DirectionRight)

        compose.onNodeWithText("Carte 2-0").assertIsFocused()
    }

    @Test
    fun backClosesTheRailToo() {
        setScaffold()
        compose.onNodeWithText("Bas").requestFocus()

        compose.pressRemote(Key.DirectionLeft)
        compose.pressRemote(Key.Back)

        compose.onNodeWithText("Bas").assertIsFocused()
    }

    @Test
    fun whenTheFocusedCardVanishesTheNextKeyStaysInTheContent() {
        var shown by mutableStateOf(true)
        compose.setContent {
            NpTheme(NpThemeSettings(reducedMotion = true)) {
                NpNavigationScaffold(items, selectedId = "home", onSelect = {}, appName = "NadfriPTV") {
                    Column {
                        NpButton(text = "Haut", onClick = {})
                        if (shown) NpButton(text = "Bas", onClick = {})
                    }
                }
            }
        }
        compose.onNodeWithText("Bas").requestFocus()

        shown = false
        compose.waitForIdle()
        compose.pressRemote(Key.DirectionDown)

        compose.onNodeWithText("Haut").assertIsFocused()
        assertThat(widthOf("Accueil")).isEqualTo(NpDimens.NavItemHeight)
    }

    @Test
    fun theRailOpensQuickly() {
        setScaffold(reducedMotion = false)
        compose.onNodeWithText("Bas").requestFocus()
        compose.mainClock.autoAdvance = false

        compose.pressRemote(Key.DirectionLeft)
        compose.mainClock.advanceTimeBy(OPENED_AFTER_MS)

        assertThat(widthOf("Accueil")).isEqualTo(NpDimens.NavRailExpanded - 20.dp)
    }

    @Test
    fun withoutDestinationThereIsNoRail() {
        setScaffold(selectedId = null)

        compose.onNodeWithContentDescription("Accueil").assertDoesNotExist()
        assertThat(
            compose
                .onNodeWithText("Haut")
                .fetchSemanticsNode()
                .boundsInRoot.left,
        ).isEqualTo(0f)
    }

    private companion object {
        /** 120 ms of animation, plus a few frames. */
        const val OPENED_AFTER_MS = 200L
    }
}
