package io.github.nadfri.nadfriptv.feature.player

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.model.TrackChoice
import io.github.nadfri.nadfriptv.core.player.AudioTrack
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import io.github.nadfri.nadfriptv.core.player.SubtitleTrack
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.player.FakePlayerEngine.Opened
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import io.github.nadfri.nadfriptv.feature.player.PlayerTestFixture.Companion.MOVIE_URL
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val fixture = PlayerTestFixture()
    private val engine = fixture.engine

    /** Opens the player and keeps its state collected, as the screen does. */
    private fun TestScope.open(request: PlayRequest): PlayerViewModel {
        val viewModel = fixture.viewModel(request)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    private fun stopped(contentId: Long, positionMs: Long, type: ContentType = ContentType.MOVIE) {
        fixture.titles.positions.value = listOf(TestTitles.position(type, contentId, positionMs, 7_200_000))
    }

    @Test
    fun `a movie plays from the beginning at its remembered speed`() =
        runTest {
            fixture.repository.speeds["movie_1"] = 1.5f
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))

            assertThat(engine.opened).containsExactly(Opened(MOVIE_URL, 0, 1.5f))
            assertThat(viewModel.uiState.value.title).isEqualTo("Ligne de fuite")
            assertThat(viewModel.uiState.value.loading).isFalse()
        }

    @Test
    fun `the title leaves out the provider's tags`() =
        runTest {
            fixture.titles.movies.value = listOf(TestTitles.movie(1, "FR ★ Ligne de fuite - 2025 [4K]"))
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            assertThat(viewModel.uiState.value.title).isEqualTo("Ligne de fuite")
        }

    @Test
    fun `Reprendre starts where the user stopped`() =
        runTest {
            stopped(1, 2_832_000)
            open(PlayRequest.Movie(1, PlayStart.RESUME))
            assertThat(engine.opened.single().startMs).isEqualTo(2_832_000)
        }

    @Test
    fun `the resume window starts on its own after 6 s`() =
        runTest {
            stopped(1, 2_832_000)
            val viewModel = open(PlayRequest.Movie(1, PlayStart.ASK))

            assertThat(engine.opened).isEmpty()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Resume(2_832_000, 7_200_000, 6))
            advanceTimeBy(5_500)
            assertThat((viewModel.uiState.value.overlay as PlayerOverlay.Resume).secondsLeft).isEqualTo(1)
            advanceTimeBy(600)
            assertThat(engine.opened.single().startMs).isEqualTo(2_832_000)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
        }

    @Test
    fun `moving the position in the resume window stops the countdown`() =
        runTest {
            stopped(1, 2_832_000)
            val viewModel = open(PlayRequest.Movie(1, PlayStart.ASK))
            viewModel.onEvent(PlayerEvent.AdjustResume(30_000))
            advanceTimeBy(10_000)
            assertThat(engine.opened).isEmpty()

            viewModel.onEvent(PlayerEvent.ResumeHere)
            runCurrent()
            assertThat(engine.opened.single().startMs).isEqualTo(2_862_000)
        }

    @Test
    fun `a content barely started plays from the beginning without asking`() =
        runTest {
            stopped(1, 12_000)
            open(PlayRequest.Movie(1, PlayStart.ASK))
            assertThat(engine.opened.single().startMs).isEqualTo(0)
        }

    @Test
    fun `French audio is chosen first and subtitles stay off`() =
        runTest {
            open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.tracks(
                audio = listOf(AudioTrack("0:0", "eng", null, 2), AudioTrack("0:1", "fre", null, 6)),
                subtitles = listOf(SubtitleTrack("1:0", "fr", null, false)),
            )
            runCurrent()
            assertThat(engine.state.value.selectedAudioId).isEqualTo("0:1")
            assertThat(engine.state.value.selectedSubtitleId).isNull()
        }

    @Test
    fun `English audio turns French subtitles on, and a choice is remembered for the series`() =
        runTest {
            val viewModel = open(PlayRequest.Episode(7, 71, PlayStart.BEGINNING))
            fixture.tracks(
                audio = listOf(AudioTrack("0:0", "en", null, 2)),
                subtitles = listOf(SubtitleTrack("1:0", "en", null, false), SubtitleTrack("1:1", "fr", null, false)),
            )
            runCurrent()
            assertThat(engine.state.value.selectedSubtitleId).isEqualTo("1:1")

            viewModel.onEvent(PlayerEvent.SelectSubtitles(null))
            runCurrent()
            assertThat(fixture.repository.tracks["series_7"]).isEqualTo(TrackChoice("en", null, subtitlesOff = true))
            // « Désactivés » closes the list, after the app language.
            assertThat(
                viewModel.uiState.value.subtitles
                    .map { it.id },
            ).containsExactly("1:1", "1:0", null).inOrder()
        }

    @Test
    fun `a new episode launched is no longer new, the others stay so`() =
        runTest {
            fixture.newEpisodes.bySeries.value =
                mapOf(7L to NewEpisodes(setOf(EpisodeKey(1, 2), EpisodeKey(2, 1)), setOf(1), detectedAt = 0))

            open(PlayRequest.Episode(7, 72, PlayStart.BEGINNING))

            assertThat(
                fixture.newEpisodes.bySeries.value[7]
                    ?.episodes,
            ).containsExactly(EpisodeKey(2, 1))
        }

    @Test
    fun `a new speed is kept for the whole series`() =
        runTest {
            val viewModel = open(PlayRequest.Episode(7, 71, PlayStart.BEGINNING))
            viewModel.onEvent(PlayerEvent.SelectSpeed(1.25f))
            runCurrent()
            assertThat(fixture.repository.speeds["series_7"]).isEqualTo(1.25f)
            assertThat(engine.state.value.speed).isEqualTo(1.25f)
        }

    @Test
    fun `skipping to the next episode hides the open controls`() =
        runTest {
            val viewModel = open(PlayRequest.Episode(7, 71, PlayStart.BEGINNING))
            viewModel.onEvent(PlayerEvent.KeyPressed)
            runCurrent()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Controls)

            viewModel.onEvent(PlayerEvent.Skip(1))
            runCurrent()

            assertThat(viewModel.uiState.value.episode).isEqualTo(EpisodeLabel(1, 2, "Le Signal"))
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
        }

    @Test
    fun `the end of an episode saves it as watched and goes on to the next one`() =
        runTest {
            val viewModel = open(PlayRequest.Episode(7, 72, PlayStart.BEGINNING))
            assertThat(viewModel.uiState.value.hasPrevious).isTrue()
            fixture.playing(durationMs = 3_000_000, positionMs = 3_000_000)
            engine.state.value = engine.state.value.copy(status = PlayerStatus.ENDED, playing = false)
            runCurrent()

            assertThat(
                fixture.repository.saved
                    .last()
                    .contentId,
            ).isEqualTo(72)
            assertThat(
                fixture.repository.saved
                    .last()
                    .positionMs,
            ).isEqualTo(3_000_000)
            // The last episode of season 1 leads to the first of season 2.
            assertThat(engine.opened.last().url).endsWith("/episode/81.mkv")
            assertThat(viewModel.uiState.value.episode).isEqualTo(EpisodeLabel(2, 1, "Retour"))
        }

    @Test
    fun `the next-episode card counts the last ten seconds and can be cancelled`() =
        runTest {
            val viewModel = open(PlayRequest.Episode(7, 71, PlayStart.BEGINNING))
            fixture.playing(durationMs = 3_000_000, positionMs = 2_993_500)
            runCurrent()
            assertThat(viewModel.uiState.value.nextUp).isEqualTo(NextUpUi(EpisodeLabel(1, 2, "Le Signal"), 7))

            viewModel.onEvent(PlayerEvent.NextUpCancel)
            runCurrent()
            assertThat(viewModel.uiState.value.nextUp).isNull()
        }

    @Test
    fun `the end of a movie leaves the player`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 7_200_000)
            engine.state.value = engine.state.value.copy(status = PlayerStatus.ENDED, playing = false)
            runCurrent()
            assertThat(viewModel.uiState.value.exit).isTrue()
            assertThat(engine.stopped).isEqualTo(1)
        }

    @Test
    fun `quick seeks accumulate while buffering and the hint hides after the last press`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 60_000)
            runCurrent()

            viewModel.onEvent(PlayerEvent.QuickSeek(forward = true))
            runCurrent()
            assertThat(viewModel.uiState.value.seekHintForward).isTrue()
            engine.positionMs = 60_000
            engine.state.value = engine.state.value.copy(status = PlayerStatus.BUFFERING, playing = false)
            advanceTimeBy(900)
            viewModel.onEvent(PlayerEvent.QuickSeek(forward = false))
            runCurrent()

            assertThat(engine.seeks).containsExactly(70_000L, 60_000L).inOrder()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
            advanceTimeBy(900)
            assertThat(viewModel.uiState.value.seekHintForward).isFalse()
            advanceTimeBy(400)
            assertThat(viewModel.uiState.value.seekHintForward).isNull()
        }

    @Test
    fun `presses of 30 s add up and show at once, while the stream is still getting there`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 60_000)
            viewModel.onEvent(PlayerEvent.KeyPressed)
            runCurrent()

            repeat(3) {
                viewModel.onEvent(PlayerEvent.SeekBy(30_000))
                // A slow stream: the player still reports where it was, and loads.
                engine.positionMs = 60_000
                engine.state.value = engine.state.value.copy(status = PlayerStatus.BUFFERING, playing = false)
                runCurrent()
            }

            assertThat(engine.seeks).containsExactly(90_000L, 120_000L, 150_000L).inOrder()
            assertThat(viewModel.uiState.value.positionMs).isEqualTo(150_000)
            viewModel.onEvent(PlayerEvent.SeekBy(-30_000))
            assertThat(engine.seeks.last()).isEqualTo(120_000)

            // Once there and playing again, the player's own position is shown.
            engine.positionMs = 120_500
            engine.state.value = engine.state.value.copy(status = PlayerStatus.READY, playing = true)
            advanceTimeBy(3_000)
            runCurrent()
            assertThat(viewModel.uiState.value.positionMs).isAtLeast(120_500)
        }

    @Test
    fun `paused, the bar stays where the presses of 30 s went once the stream is there`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 9_000)
            viewModel.onEvent(PlayerEvent.KeyPressed)
            runCurrent()
            viewModel.onEvent(PlayerEvent.TogglePlay)
            runCurrent()

            repeat(3) { viewModel.onEvent(PlayerEvent.SeekBy(30_000)) }
            runCurrent()
            assertThat(viewModel.uiState.value.positionMs).isEqualTo(99_000)

            // Seen on the TV emulator: the bar went back to 0:09 while the picture was at 1:39.
            advanceTimeBy(3_000)
            runCurrent()
            assertThat(viewModel.uiState.value.positionMs).isEqualTo(99_000)
        }

    @Test
    fun `with the bar hidden, the playing position leaves the screen state alone`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 60_000)
            runCurrent()
            val bare = viewModel.uiState.value

            engine.positionMs = 70_000
            advanceTimeBy(3_000)
            runCurrent()
            assertThat(viewModel.uiState.value).isSameInstanceAs(bare)

            viewModel.onEvent(PlayerEvent.KeyPressed)
            runCurrent()
            assertThat(viewModel.uiState.value.positionMs).isEqualTo(70_000)
        }

    @Test
    fun `the position is saved while playing and when pausing`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 60_000)
            runCurrent()
            assertThat(fixture.repository.saved.map { it.positionMs }).containsExactly(60_000L)

            engine.positionMs = 65_000
            viewModel.onEvent(PlayerEvent.TogglePlay)
            runCurrent()
            assertThat(
                fixture.repository.saved
                    .last()
                    .positionMs,
            ).isEqualTo(65_000)
        }

    @Test
    fun `a title gone from the catalogue or a lost connection is explained`() =
        runTest {
            assertThat(open(PlayRequest.Movie(99, PlayStart.BEGINNING)).uiState.value.problem)
                .isEqualTo(PlayerProblem.NOT_FOUND)
            fixture.repository.noConnection = true
            assertThat(open(PlayRequest.Movie(1, PlayStart.BEGINNING)).uiState.value.problem)
                .isEqualTo(PlayerProblem.NO_CONNECTION)
        }
}
