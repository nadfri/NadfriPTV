package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class MovieSheetScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val state =
        MovieSheetUiState(loading = false, title = "Ligne de fuite", year = 2025, rating = 7.4f, genre = "Thriller")

    private fun show(
        uiState: MovieSheetUiState,
        actions: MovieSheetActions = MovieSheetActions(),
    ) {
        compose.setContent { NpTheme { MovieSheetScreen(uiState, actions) } }
    }

    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun `a movie never started lands on Lecture`() {
        show(state)
        compose.onNodeWithText("Lecture").assertIsFocused()
        compose.onNodeWithText("FILM · THRILLER").assertIsDisplayed()
    }

    @Test
    fun `a started movie resumes, or starts over from the beginning`() {
        val played = mutableListOf<Boolean>()
        show(state.copy(resume = MovieResume(1_800_000, 7_200_000)), MovieSheetActions(onPlay = { played += it }))
        compose.onNodeWithText("Reprendre").assertIsFocused()
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertThat(played).containsExactly(false, true).inOrder()
        compose.onNodeWithText("Arrêté à", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the list button toggles Ma liste`() {
        var toggled = 0
        show(state, MovieSheetActions(onToggleFavorite = { toggled++ }))
        press(Key.DirectionRight)
        compose.onNodeWithText("Ma liste").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(toggled).isEqualTo(1)
    }

    @Test
    fun `a removed movie says so`() {
        show(MovieSheetUiState(loading = false, missing = true))
        compose.onNodeWithText("plus proposé", substring = true).assertIsDisplayed()
    }
}
