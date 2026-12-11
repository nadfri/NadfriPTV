package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.ui.player.PlayerChoice
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerActions
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class SeriesSheetScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val state =
        SeriesSheetUiState(
            loading = false,
            title = "Les Veilleurs",
            seasons = listOf(SeasonItem(1, 2), SeasonItem(2, 3)),
            selectedSeason = 2,
            episodes =
                listOf(
                    EpisodeItem(21, 1, "Le registre", 3_000_000, null, null, watched = true),
                    EpisodeItem(22, 2, "La relève", 3_000_000, 0.2f, 2_400_000, false, plot = "Une nuit de garde."),
                ),
            play = SeriesPlay(22, 2, 2, resumable = true, started = true),
        )

    private fun show(
        uiState: SeriesSheetUiState,
        actions: SeriesSheetActions = SeriesSheetActions(),
    ) {
        compose.setContent { NpTheme { SeriesSheetScreen(uiState, actions) } }
    }

    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun `the main button resumes the episode where the user stopped`() {
        val played = mutableListOf<Pair<Long, PlayStart>>()
        show(state, SeriesSheetActions(onPlay = { id, start -> played += id to start }))
        compose.onNodeWithText("Reprendre S2 · É2").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(played).containsExactly(22L to PlayStart.RESUME)
    }

    @Test
    fun `episodes say how long they last, what is left and what is watched`() {
        show(state)
        compose.onNodeWithText("50 min · Vu").assertIsDisplayed()
        compose.onNodeWithText("50 min · il reste 40 min").assertIsDisplayed()
        compose.onNodeWithText("Saison 2").assertIsDisplayed()
    }

    @Test
    fun `new episodes wear a pill by the actions and a dot on their season`() {
        val fresh = state.copy(seasons = listOf(SeasonItem(1, 2), SeasonItem(2, 3, hasNew = true)))
        show(fresh.copy(newEpisodes = NewEpisodesBadge.Episodes(2)))

        compose.onNodeWithText("2 nouveaux épisodes").assertIsDisplayed()
        compose.onNodeWithContentDescription("Nouveaux épisodes", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `the sheet counts the episodes and shows their summary`() {
        show(state)
        compose.onNodeWithText("5 épisodes").assertIsDisplayed()
        compose.onNodeWithText("3 ép.").assertIsDisplayed()
        compose.onNodeWithText("Une nuit de garde.").assertIsDisplayed()
    }

    @Test
    fun `the player button opens the list of players and plays nothing`() {
        val played = mutableListOf<Pair<Long, PlayStart>>()
        var opened = 0
        val actions =
            SeriesSheetActions(
                onPlay = { id, start -> played += id to start },
                player = PlayerPickerActions(onOpen = { opened++ }),
            )
        val start = state.copy(play = SeriesPlay(11, 1, 1, resumable = false, started = false))
        show(start, actions)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        compose.onNodeWithText("ExoPlayer").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(opened).isEqualTo(1)
        assertThat(played).isEmpty()
    }

    @Test
    fun `the trailer sits after the play buttons, before the list button`() {
        val asked = mutableListOf<String>()
        show(state.copy(trailerId = "abc123"), SeriesSheetActions(onTrailer = { asked += it }))
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        compose.onNodeWithText("Bande-annonce").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(asked).containsExactly("abc123")
    }

    @Test
    fun `every action and the new episodes pill fit beside each other`() {
        val busy =
            state.copy(
                play = SeriesPlay(22, 12, 24, resumable = true, started = true),
                trailerId = "abc123",
                newEpisodes = NewEpisodesBadge.Episodes(12),
            )
        show(busy)
        val pill = compose.onNodeWithText("12 nouveaux épisodes").getUnclippedBoundsInRoot()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        // Within the right margin the episode cards keep too, not only on the screen.
        assertThat(pill.right).isAtMost(screen.right - 48.dp)
    }

    @Test
    fun `without a trailer there is no trailer button`() {
        show(state)
        compose.onNodeWithText("Bande-annonce").assertDoesNotExist()
    }

    @Test
    fun `the list of players offers ExoPlayer first and the remembered one is checked`() {
        var chosen: PlayerChoice? = PlayerChoice("none", "none")
        val vlc = PlayerChoice("org.videolan.vlc", "VLC")
        val picking = PlayerPickerState("VLC", "org.videolan.vlc", choices = listOf(vlc))
        show(state.copy(player = picking), SeriesSheetActions(player = PlayerPickerActions(onChoose = { chosen = it })))
        compose.waitForIdle()

        compose.onNodeWithText("Lire avec").assertExists()
        // The dialog is a window of its own: the key goes there, to the first row (ExoPlayer) that has the focus.
        compose.onNodeWithText("Lire avec").performKeyInput { pressKey(Key.DirectionCenter) }
        assertThat(chosen).isNull()
    }

    @Test
    fun `a series never started offers to watch it`() {
        show(state.copy(play = SeriesPlay(11, 1, 1, resumable = false, started = false)))
        compose.onNodeWithText("Regarder").assertIsFocused()
    }

    @Test
    fun `without episodes there is nothing to play, the list button has the focus`() {
        show(state.copy(episodes = emptyList(), seasons = emptyList(), play = null))
        compose.onNodeWithText("Regarder").assertDoesNotExist()
        compose.onNodeWithContentDescription("Ajouter aux favoris").assertIsFocused()
    }

    @Test
    fun `episodes arriving after the sheet give the focus to the main button`() {
        var uiState by mutableStateOf(state.copy(episodes = emptyList(), seasons = emptyList(), play = null))
        compose.setContent { NpTheme { SeriesSheetScreen(uiState, SeriesSheetActions()) } }
        compose.onNodeWithContentDescription("Ajouter aux favoris").assertIsFocused()
        uiState = state
        compose.onNodeWithText("Reprendre S2 · É2").assertIsFocused()
    }

    @Test
    fun `while the series is read, the sheet shows neither an empty heart nor no episode`() {
        show(SeriesSheetUiState())
        compose.onNodeWithText("Retour").assertExists()
        compose.onNodeWithContentDescription("Ajouter aux favoris").assertDoesNotExist()
        compose.onNodeWithText("Aucun épisode pour le moment.").assertDoesNotExist()
    }

    @Test
    fun `while the provider answers, the episodes are loading`() {
        show(state.copy(episodes = emptyList(), episodesLoading = true))
        compose.onNodeWithText("Chargement des épisodes…").assertIsDisplayed()
    }
}
