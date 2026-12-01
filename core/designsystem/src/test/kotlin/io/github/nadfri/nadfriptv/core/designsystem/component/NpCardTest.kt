package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NpCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun dPadMovesThroughAGridOfPosters() {
        compose.setContent {
            NpTheme {
                Column {
                    Row {
                        NpCard(title = "Film A", onClick = {})
                        NpCard(title = "Film B", onClick = {})
                    }
                    Row {
                        NpCard(title = "Film C", onClick = {})
                        NpCard(title = "Film D", onClick = {})
                    }
                }
            }
        }
        compose.onNodeWithText("Film A").requestFocus()

        compose.pressRemote(Key.DirectionRight)
        compose.onNodeWithText("Film B").assertIsFocused()

        compose.pressRemote(Key.DirectionDown)
        compose.onNodeWithText("Film D").assertIsFocused()
    }

    @Test
    fun showsTheNewEpisodesBadgeAndSubtitle() {
        compose.setContent {
            NpTheme {
                NpCard(title = "Série", subtitle = "Saison 2", badge = "3 nouveaux épisodes", onClick = {})
            }
        }

        compose.onNodeWithText("3 nouveaux épisodes", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Saison 2", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun spec9ShowsTheRatingOnThePosterOnlyWhenThereIsOne() {
        compose.setContent {
            NpTheme {
                Row {
                    NpCard(title = "Noté", rating = "7,4", onClick = {})
                    NpCard(title = "Sans note", format = NpCardFormat.Wide, onClick = {})
                }
            }
        }

        compose.onNodeWithText("7,4", useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithText(",", substring = true, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `the rating and the qualities under it are chips of one width`() {
        compose.setContent {
            NpTheme {
                NpCard(
                    title = "Film",
                    rating = "--",
                    qualities = listOf(NpMark("4K", highlighted = true), NpMark("FHD")),
                    onClick = {},
                )
            }
        }

        val widths =
            listOf("--", "4K", "FHD").map { chip ->
                compose
                    .onNodeWithText(chip, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .size.width
            }
        val poster =
            compose
                .onRoot()
                .fetchSemanticsNode()
                .size.width
        assertThat(widths.toSet()).hasSize(1)
        // As wide as « FHD », not as the poster.
        assertThat(widths.first()).isLessThan(poster / 3)
    }
}
