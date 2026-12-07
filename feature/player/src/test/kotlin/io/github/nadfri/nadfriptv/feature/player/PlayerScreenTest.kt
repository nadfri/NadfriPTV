package io.github.nadfri.nadfriptv.feature.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.google.common.collect.Range
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class PlayerScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<PlayerEvent>()

    private val episode =
        PlayerUiState(
            loading = false,
            title = "Les Veilleurs du Nord",
            episode = EpisodeLabel(2, 4, "Brume"),
            playing = true,
            positionMs = 1_351_000,
            durationMs = 3_038_000,
            hasPrevious = true,
            hasNext = true,
            audio =
                listOf(
                    TrackOption("0:1", "fre", null, channelCount = 6, selected = true),
                    TrackOption("0:0", "eng", null, channelCount = 2),
                ),
            subtitles = listOf(TrackOption("1:0", "en", null), TrackOption(null, null, null, selected = true)),
        )

    private fun show(state: PlayerUiState) {
        compose.setContent { NpTheme { PlayerScreen(state, { events += it }, player = null) } }
    }

    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun `opening a stream shows the brand as progress without a visible loading message`() {
        show(PlayerUiState())

        compose.onNodeWithText("NadfriPTV").assertIsDisplayed().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate),
        )
        compose.onNodeWithText("Chargement…").assertDoesNotExist()
    }

    @Test
    fun `a subtitle line is shown and announced once despite its outline`() {
        show(episode.copy(hasStarted = true, subtitleText = "Où est passé le bateau ?"))

        compose.onAllNodesWithText("Où est passé le bateau ?").assertCountEquals(1)
        compose.onNodeWithText("Où est passé le bateau ?").assertIsDisplayed()
    }

    @Test
    fun `a short playback stall does not flash a loader but a longer one does`() {
        var state by mutableStateOf(episode.copy(hasStarted = true))
        compose.setContent { NpTheme { PlayerScreen(state, {}, player = null) } }
        compose.mainClock.autoAdvance = false
        val loader = compose.onNodeWithText("NadfriPTV")

        state = state.copy(playing = false, buffering = true)
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(250)
        loader.assertDoesNotExist()
        state = state.copy(playing = true, buffering = false)
        compose.mainClock.advanceTimeBy(100)
        loader.assertDoesNotExist()

        state = state.copy(playing = false, buffering = true)
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(350)
        loader.assertIsDisplayed().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Reprise de la lecture…"),
        )
        state = state.copy(playing = true, buffering = false)
        compose.mainClock.advanceTimeByFrame()
        loader.assertDoesNotExist()
    }

    @Test
    fun `with only the picture, OK opens controls and left and right request a quick seek`() {
        show(episode)
        press(Key.DirectionCenter)
        press(Key.DirectionLeft)
        press(Key.DirectionRight)
        assertThat(events)
            .containsExactly(
                PlayerEvent.KeyPressed,
                PlayerEvent.QuickSeek(forward = false),
                PlayerEvent.QuickSeek(forward = true),
            ).inOrder()
    }

    @Test
    fun `quick seek feedback is displayed on the matching side without the controls`() {
        var state by mutableStateOf(episode.copy(seekHintForward = false))
        compose.setContent { NpTheme { PlayerScreen(state, {}, player = null) } }
        val center =
            compose
                .onRoot()
                .fetchSemanticsNode()
                .boundsInRoot.center.x
        val backward = compose.onNodeWithText("−10 s").assertIsDisplayed()
        assertThat(
            backward
                .fetchSemanticsNode()
                .boundsInRoot.center.x,
        ).isLessThan(center)

        state = state.copy(seekHintForward = true)
        val forward = compose.onNodeWithText("+10 s").assertIsDisplayed()
        assertThat(
            forward
                .fetchSemanticsNode()
                .boundsInRoot.center.x,
        ).isGreaterThan(center)
        backward.assertDoesNotExist()
        compose.onNodeWithContentDescription("Position dans la vidéo").assertDoesNotExist()
    }

    @Test
    fun `on live TV the up and down arrows change channel`() {
        show(episode.copy(live = true, episode = null))
        press(Key.DirectionUp)
        press(Key.DirectionDown)
        assertThat(events).containsExactly(PlayerEvent.Skip(1), PlayerEvent.Skip(-1))
    }

    @Test
    fun `the remote opens the channel list and focuses the current channel even far down the list`() {
        var state by mutableStateOf(PlayerUiState(loading = false, live = true, overlay = PlayerOverlay.Controls))
        compose.setContent { NpTheme { PlayerScreen(state, { events += it }, player = null) } }

        press(Key.DirectionUp)
        compose.onNodeWithContentDescription("Chaînes").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(events).contains(PlayerEvent.OpenChannels)

        val channels = (1L..30L).map { ChannelOption(it, "Canal $it") }
        state = state.copy(overlay = PlayerOverlay.Channels(channels, currentChannelId = 18))
        compose.onNodeWithText("Canal 18").assertIsFocused().assertIsSelected()
        events.clear()
        press(Key.DirectionDown)
        compose.onNodeWithText("Canal 19").assertIsFocused()
        assertThat(events).isEmpty()
        press(Key.DirectionCenter)
        press(Key.Back)
        assertThat(events).containsExactly(PlayerEvent.SelectChannel(19), PlayerEvent.Back).inOrder()
    }

    @Test
    fun `the channel list focuses its first channel when the one playing is not in it`() {
        val channels = (1L..3L).map { ChannelOption(it, "Canal $it") }
        val overlay = PlayerOverlay.Channels(channels, currentChannelId = 99)
        compose.setContent {
            NpTheme { PlayerScreen(PlayerUiState(loading = false, live = true, overlay = overlay), { }, null) }
        }

        compose.onNodeWithText("Canal 1").assertIsFocused().assertIsNotSelected()
    }

    @Test
    fun `the controls show what plays, focus pause, and audio comes before subtitles`() {
        show(episode.copy(overlay = PlayerOverlay.Controls))
        compose.onNodeWithText("Les Veilleurs du Nord").assertIsDisplayed()
        compose.onNodeWithText("S2 · É4 « Brume »").assertIsDisplayed()
        compose.onNodeWithText("22:31").assertIsDisplayed()
        compose.onNodeWithContentDescription("Pause").assertIsFocused()
        compose.onNodeWithContentDescription("Chaînes").assertDoesNotExist()
        compose.onNodeWithText("FR 5.1").assertIsDisplayed()

        press(Key.DirectionCenter)
        assertThat(events).contains(PlayerEvent.TogglePlay)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        compose.onNodeWithContentDescription("Piste audio").assertIsFocused()
    }

    @Test
    fun `the controls name the built-in player ExoPlayer, as the chooser does`() {
        show(episode.copy(live = true, episode = null, overlay = PlayerOverlay.Controls))
        compose.onNodeWithText("ExoPlayer", substring = true).assertIsDisplayed()
        compose.onAllNodesWithText("Défaut", substring = true).assertCountEquals(0)
    }

    @Test
    fun `after the controls close on next episode OK can open them again`() {
        var state by mutableStateOf(episode.copy(overlay = PlayerOverlay.Controls))
        compose.setContent { NpTheme { PlayerScreen(state, { events += it }, player = null) } }
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        compose.onNodeWithContentDescription("Épisode suivant").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(events).contains(PlayerEvent.Skip(1))

        state = PlayerUiState(loading = true)
        compose.waitForIdle()
        state = episode.copy(episode = EpisodeLabel(2, 5, "L'Aube"))
        compose.onNodeWithContentDescription("Pause").assertDoesNotExist()

        events.clear()
        press(Key.DirectionCenter)
        assertThat(events).containsExactly(PlayerEvent.KeyPressed)

        state = state.copy(overlay = PlayerOverlay.Controls)
        compose.onNodeWithContentDescription("Pause").assertIsFocused()
    }

    @Test
    fun `up from the buttons reaches the progress bar, a tap moves 10 s and lets go`() {
        show(episode.copy(overlay = PlayerOverlay.Controls))
        press(Key.DirectionUp)
        compose.onNodeWithContentDescription("Position dans la vidéo").assertIsFocused()
        press(Key.DirectionRight)
        assertThat(events.filterIsInstance<PlayerEvent.SeekTo>()).containsExactly(PlayerEvent.SeekTo(1_361_000))
    }

    @Test
    fun `holding an arrow on the progress bar goes much further, in one jump`() {
        show(episode.copy(overlay = PlayerOverlay.Controls))
        press(Key.DirectionUp)
        compose.onRoot().performKeyInput {
            keyDown(Key.DirectionRight)
            advanceEventTime(3_000)
            keyUp(Key.DirectionRight)
        }
        val seeks = events.filterIsInstance<PlayerEvent.SeekTo>()
        assertThat(seeks).hasSize(1)
        assertThat(seeks.single().positionMs).isGreaterThan(1_351_000L + 600_000)
    }

    @Test
    fun `on a movie the arrows reach the settings buttons across the bar`() {
        show(episode.copy(overlay = PlayerOverlay.Controls, episode = null, hasPrevious = false, hasNext = false))
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        compose.onNodeWithContentDescription("Piste audio").assertIsFocused()
    }

    @Test
    fun `the settings list the audio tracks by language name, the app language first`() {
        show(episode.copy(overlay = PlayerOverlay.Settings(SettingsSection.AUDIO)))
        compose.onNodeWithText("Français · 5.1").assertIsFocused()
        compose.onNodeWithText("Anglais · 2.0").assertIsDisplayed()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertThat(events).containsExactly(PlayerEvent.SelectAudio("0:0"))
    }

    @Test
    fun `the bubble opens above its button and keeps the focus`() {
        show(episode.copy(overlay = PlayerOverlay.Settings(SettingsSection.AUDIO)))
        val button = compose.onNodeWithContentDescription("Piste audio").fetchSemanticsNode().boundsInRoot
        val choice = compose.onNodeWithText("Anglais · 2.0").fetchSemanticsNode().boundsInRoot
        assertThat(choice.bottom).isLessThan(button.top)
        assertThat(button.center.x).isIn(Range.closed(choice.left - 120f, choice.right + 120f))

        press(Key.DirectionUp)
        press(Key.DirectionLeft)
        press(Key.DirectionRight)
        compose.onNodeWithText("Français · 5.1").assertIsFocused()
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        compose.onNodeWithText("Anglais · 2.0").assertIsFocused()
    }

    @Test
    fun `when the bubble closes, its button gets the focus back`() {
        var state by mutableStateOf(episode.copy(overlay = PlayerOverlay.Settings(SettingsSection.SPEED)))
        compose.setContent { NpTheme { PlayerScreen(state, { events += it }, player = null) } }
        compose.onNodeWithContentDescription("Vitesse").assertIsNotFocused()

        state = state.copy(overlay = PlayerOverlay.Controls)

        compose.onNodeWithContentDescription("Vitesse").assertIsFocused()
    }

    @Test
    fun `every press of Back reaches the player, even with a settings list focused`() {
        show(episode.copy(overlay = PlayerOverlay.Settings(SettingsSection.AUDIO)))
        press(Key.Back)
        press(Key.Back)
        assertThat(events).containsExactly(PlayerEvent.Back, PlayerEvent.Back)
    }

    @Test
    fun `the resume window counts down and the arrows move the position`() {
        show(episode.copy(overlay = PlayerOverlay.Resume(2_832_000, 7_443_000, 6)))
        compose.onNodeWithText("Reprendre à 47:12").assertIsFocused()
        compose.onNodeWithText("Reprise automatique dans 6 s").assertIsDisplayed()
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertThat(events).containsExactly(PlayerEvent.AdjustResume(30_000), PlayerEvent.ResumeFromStart)
    }

    @Test
    fun `the next episode card plays it now`() {
        show(episode.copy(nextUp = NextUpUi(EpisodeLabel(2, 5, "Le Signal"), 6)))
        compose.onNodeWithText("Épisode suivant dans 6 s").assertIsDisplayed()
        compose.onNodeWithText("Lire maintenant").assertIsFocused()
        press(Key.DirectionCenter)
        assertThat(events).containsExactly(PlayerEvent.NextUpNow)
    }

    @Test
    fun `a stream refused by the server shows its code and Retour leaves`() {
        show(episode.copy(problem = PlayerProblem.REFUSED, problemCode = 503))
        compose.onNodeWithText("code 503", substring = true).assertIsDisplayed()
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertThat(events).containsExactly(PlayerEvent.Back)
    }

    @Test
    fun `a stream the device cannot read offers another player`() {
        show(episode.copy(problem = PlayerProblem.UNSUPPORTED))
        compose.onNodeWithText("Réessayer").assertIsFocused()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertThat(events).containsExactly(PlayerEvent.OpenChooser)
    }

    @Test
    fun `the chooser says once where it starts, and how each player hands the position back`() {
        val mx = ExternalPlayerApp("com.mxtech.videoplayer.ad", "MX Player")
        val players = listOf(PlayerTestFixture.VLC, mx, PlayerTestFixture.OTHER)
        show(episode.copy(overlay = PlayerOverlay.Chooser(players, defaultPackage = null, startMs = 600_000)))
        compose.onNodeWithText("Les Veilleurs du Nord · reprise à 10:00").assertIsDisplayed()
        compose.onNodeWithText("ExoPlayer").assertIsFocused()
        // VLC is opened on its own (no result on Android TV): its position is estimated too.
        compose.onAllNodesWithText("Reprise exacte au retour").assertCountEquals(1)
        compose.onAllNodesWithText("Reprise estimée au retour, à ajuster").assertCountEquals(2)

        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertThat(events).containsExactly(PlayerEvent.ChoosePlayer(PlayerTestFixture.VLC, always = false))
    }
}
