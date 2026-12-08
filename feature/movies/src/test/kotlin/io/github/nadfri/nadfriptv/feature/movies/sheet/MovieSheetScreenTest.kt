package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.ui.PosterItem
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerActions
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
    fun `while the film is read, the sheet shows neither an empty heart nor a button`() {
        show(MovieSheetUiState())
        compose.onNodeWithText("Retour").assertExists()
        compose.onNodeWithContentDescription("Ajouter aux favoris").assertDoesNotExist()
        compose.onNodeWithText("Lecture").assertDoesNotExist()
    }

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
    fun `the list button toggles Favoris`() {
        var toggled = 0
        show(state, MovieSheetActions(onToggleFavorite = { toggled++ }))
        press(Key.DirectionRight)
        compose.onNodeWithContentDescription("Ajouter aux favoris").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(toggled).isEqualTo(1)
    }

    @Test
    fun `the trailer and another player sit beside the list button`() {
        val asked = mutableListOf<String>()
        val actions =
            MovieSheetActions(
                onTrailer = { asked += it },
                player = PlayerPickerActions(onOpen = { asked += "players" }),
            )
        show(state.copy(trailerId = "abc123"), actions)
        press(Key.DirectionRight)
        compose.onNodeWithText("Bande-annonce").assertIsFocused()
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        compose.onNodeWithText("ExoPlayer").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(asked).containsExactly("abc123", "players").inOrder()
    }

    @Test
    fun `without a trailer there is no trailer button`() {
        show(state)
        compose.onNodeWithText("Bande-annonce").assertDoesNotExist()
        compose.onNodeWithText("Retour").assertIsDisplayed()
    }

    @Test
    fun `« Retour » and what the film is share the first line`() {
        show(state)
        val back = compose.onNodeWithText("Retour").getUnclippedBoundsInRoot()
        val kind = compose.onNodeWithText("FILM · THRILLER").getUnclippedBoundsInRoot()
        assertThat(kind.top).isLessThan(back.bottom)
        assertThat(kind.bottom).isGreaterThan(back.top)
    }

    @Test
    fun `seven similar films sit under the buttons, Down from Lecture reaches the first`() {
        val opened = mutableListOf<Long>()
        val similar = (1L..SIMILAR_COLUMNS).map { PosterItem(it, "Voisin $it", null, null, 2024) }
        show(state.copy(similar = similar), MovieSheetActions(onOpenMovie = { opened += it }))
        compose.onNodeWithText("Voisin 7").assertExists()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertThat(opened).containsExactly(1L)
    }

    @Test
    fun `a removed movie says so`() {
        show(MovieSheetUiState(loading = false, missing = true))
        compose.onNodeWithText("plus proposé", substring = true).assertIsDisplayed()
    }
}
