package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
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
    fun `new episodes sit at the bottom of the poster, over its tags and far from the rating`() {
        compose.setContent {
            NpTheme {
                NpCard(
                    title = "Série",
                    subtitle = "Saison 2",
                    newEpisodes = "3 nouveaux épisodes",
                    rating = "7,4",
                    tags = listOf("3 saisons"),
                    onClick = {},
                )
            }
        }

        val pill = compose.onNodeWithText("3 nouveaux épisodes", useUnmergedTree = true).getBoundsInRoot()
        // The marks are drawn over the whole poster: their node gives its bounds.
        val poster = compose.onNodeWithText("3 saisons", useUnmergedTree = true).getBoundsInRoot()
        assertThat(pill.top).isGreaterThan(poster.top + 100.dp)
        // Over the tags (a chip about 19 dp high, 8 dp from the bottom), not on them.
        assertThat(pill.bottom).isAtMost(poster.bottom - 8.dp - 18.dp)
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
    fun `the rating, the qualities and the tags are on the poster for accessibility and tests`() {
        compose.setContent {
            NpTheme {
                NpCard(
                    title = "Film",
                    rating = "--",
                    qualities = listOf(NpMark("4K", highlighted = true), NpMark("FHD")),
                    tags = listOf("EN"),
                    onClick = {},
                )
            }
        }

        listOf("--", "4K", "FHD", "EN").forEach { compose.onNodeWithText(it, useUnmergedTree = true).assertExists() }
    }

    @Test
    fun theHeartLeavesTheBadgeWhereItIsAndSitsBottomRight() {
        val favorite = mutableStateOf(false)
        compose.setContent {
            NpTheme { NpCard(title = "Film", badge = "Nouveau", favorite = favorite.value, onClick = {}) }
        }
        val before = compose.onNodeWithText("Nouveau", useUnmergedTree = true).getBoundsInRoot()
        favorite.value = true
        compose.waitForIdle()
        assertThat(compose.onNodeWithText("Nouveau", useUnmergedTree = true).getBoundsInRoot()).isEqualTo(before)
        val heart = compose.onNodeWithTag(NP_FAVORITE_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertThat(heart.top).isGreaterThan(before.bottom)
    }
}
