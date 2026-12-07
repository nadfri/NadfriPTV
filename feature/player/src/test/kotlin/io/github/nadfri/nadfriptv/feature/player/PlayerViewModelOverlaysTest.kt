package io.github.nadfri.nadfriptv.feature.player

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResult
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.player.PlayerError
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import io.github.nadfri.nadfriptv.feature.player.PlayerTestFixture.Companion.OTHER
import io.github.nadfri.nadfriptv.feature.player.PlayerTestFixture.Companion.VLC
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** Live TV, external players and the windows over the picture. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelOverlaysTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val fixture = PlayerTestFixture()
    private val engine = fixture.engine

    private fun TestScope.open(request: PlayRequest): PlayerViewModel {
        val viewModel = fixture.viewModel(request)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `a channel plays its preferred quality and zaps through its merged category`() =
        runTest {
            val viewModel = open(PlayRequest.Channel(11))
            val state = viewModel.uiState.value
            assertThat(state.title).isEqualTo("Canal Un")
            assertThat(state.live).isTrue()
            assertThat(state.qualities.map { it.quality }).containsExactly(Quality.FHD, Quality.HD).inOrder()
            assertThat(state.qualities.single { it.selected }.key).isEqualTo(QualityKey.Variant(11))

            viewModel.onEvent(PlayerEvent.Skip(1))
            runCurrent()
            assertThat(engine.opened.last().url).isEqualTo("http://stream.test/live/20")
            assertThat(viewModel.uiState.value.title).isEqualTo("Canal Deux")
            // Zapping back from the first channel wraps to the last one.
            viewModel.onEvent(PlayerEvent.Skip(-1))
            runCurrent()
            viewModel.onEvent(PlayerEvent.Skip(-1))
            runCurrent()
            assertThat(viewModel.uiState.value.title).isEqualTo("Canal Trois")
            // Each zap is traced for the zapping benchmark.
            assertThat(engine.zaps).isEqualTo(3)
        }

    @Test
    fun `each channel watched is noted for Vus recemment, with no position to resume`() =
        runTest {
            val viewModel = open(PlayRequest.Channel(11))
            fixture.now = 5_000
            viewModel.onEvent(PlayerEvent.Skip(1))
            runCurrent()

            val noted = fixture.repository.saved.filter { it.contentType == ContentType.LIVE }
            assertThat(noted.map { it.contentId }).containsExactly(11L, 20L).inOrder()
            assertThat(noted.last().updatedAt).isEqualTo(5_000)
            assertThat(noted.map { it.positionMs to it.durationMs }.toSet()).containsExactly(0L to 0L)
        }

    @Test
    fun `browsing leaves the live stream playing until a different merged channel is chosen`() =
        runTest {
            val viewModel = open(PlayRequest.Channel(20))
            fixture.playing(durationMs = 0, positionMs = 0)
            viewModel.onEvent(PlayerEvent.KeyPressed)
            viewModel.onEvent(PlayerEvent.OpenChannels)
            advanceTimeBy(5_001)

            val panel = viewModel.uiState.value.overlay as PlayerOverlay.Channels
            assertThat(panel.options.map { it.title })
                .containsExactly("Canal Un", "Canal Deux", "Canal Trois")
                .inOrder()
            assertThat(viewModel.uiState.value.playing).isTrue()
            assertThat(engine.opened).hasSize(1)

            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
            assertThat(viewModel.uiState.value.exit).isFalse()
            assertThat(engine.stopped).isEqualTo(0)

            viewModel.onEvent(PlayerEvent.KeyPressed)
            viewModel.onEvent(PlayerEvent.OpenChannels)
            viewModel.onEvent(PlayerEvent.SelectChannel(20))
            runCurrent()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
            assertThat(engine.opened).hasSize(1)

            viewModel.onEvent(PlayerEvent.KeyPressed)
            viewModel.onEvent(PlayerEvent.OpenChannels)
            viewModel.onEvent(PlayerEvent.SelectChannel(panel.options.first().channelId))
            runCurrent()
            assertThat(engine.opened.map { it.url })
                .containsExactly("http://stream.test/live/20", "http://stream.test/live/11")
                .inOrder()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
        }

    @Test
    fun `another quality of a channel is another stream`() =
        runTest {
            val viewModel = open(PlayRequest.Channel(11))
            viewModel.onEvent(PlayerEvent.KeyPressed)
            viewModel.onEvent(PlayerEvent.OpenSettings(SettingsSection.QUALITY))
            viewModel.onEvent(PlayerEvent.SelectQuality(QualityKey.Variant(10)))
            runCurrent()
            assertThat(engine.opened.last().url).isEqualTo("http://stream.test/live/10")
            // Only « watched » notes: live TV keeps no position to resume.
            assertThat(
                fixture.repository.saved
                    .map { it.positionMs }
                    .toSet(),
            ).containsExactly(0L)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Controls)

            advanceTimeBy(5_001)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
        }

    @Test
    fun `the player chosen by default opens at the position and VLC hands it back`() =
        runTest {
            fixture.installed = listOf(VLC)
            fixture.repository.setDefaultPlayer(VLC.packageName)
            fixture.titles.positions.value = listOf(TestTitles.position(ContentType.MOVIE, 1, 2_832_000, 7_443_000))
            val viewModel = open(PlayRequest.Movie(1, PlayStart.RESUME))

            assertThat(engine.opened).isEmpty()
            val launch = viewModel.uiState.value.externalLaunch!!
            assertThat(launch.app).isEqualTo(VLC)
            assertThat(launch.startMs).isEqualTo(2_832_000)
            viewModel.onEvent(PlayerEvent.ExternalLaunched)
            viewModel.onEvent(PlayerEvent.ExternalReturned(ExternalResult.Reported(3_000_000, 7_443_000)))
            runCurrent()

            assertThat(
                fixture.repository.saved
                    .last()
                    .positionMs,
            ).isEqualTo(3_000_000)
            assertThat(viewModel.uiState.value.exit).isTrue()
        }

    @Test
    fun `the external player reads the stream through the relay, still open after it hands back`() =
        runTest {
            fixture.installed = listOf(VLC)
            fixture.repository.setDefaultPlayer(VLC.packageName)
            val viewModel = open(PlayRequest.Movie(1, PlayStart.RESUME))

            assertThat(
                viewModel.uiState.value.externalLaunch!!
                    .url,
            ).isEqualTo(FakeStreamRelay.LOCAL)
            assertThat(fixture.relay.relayed).isNotNull()
            viewModel.onEvent(PlayerEvent.ExternalLaunched)
            viewModel.onEvent(PlayerEvent.ExternalReturned(ExternalResult.Reported(3_000_000, 7_443_000)))
            runCurrent()

            // VLC answers at once while it keeps playing in its own task: the relay stays.
            assertThat(fixture.relay.relayed).isNotNull()
        }

    @Test
    fun `another player gives an estimate to adjust before it is saved`() =
        runTest {
            fixture.installed = listOf(OTHER)
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 600_000)
            runCurrent()
            viewModel.onEvent(PlayerEvent.ChoosePlayer(OTHER, always = false))
            runCurrent()
            assertThat(
                viewModel.uiState.value.externalLaunch
                    ?.startMs,
            ).isEqualTo(600_000)
            assertThat(fixture.repository.preferences.value.defaultPlayerPackage).isNull()

            fixture.now += 300_000
            viewModel.onEvent(PlayerEvent.ExternalReturned(ExternalResult.Unreported))
            runCurrent()
            assertThat(viewModel.uiState.value.overlay)
                .isEqualTo(PlayerOverlay.Resume(900_000, 7_200_000, null, estimated = true))
            viewModel.onEvent(PlayerEvent.AdjustResume(-30_000))
            viewModel.onEvent(PlayerEvent.ResumeHere)
            runCurrent()
            assertThat(
                fixture.repository.saved
                    .last()
                    .positionMs,
            ).isEqualTo(870_000)
            assertThat(viewModel.uiState.value.exit).isTrue()
        }

    @Test
    fun `from a sheet, the estimate after another player is saved with the duration the sheet knows`() =
        runTest {
            fixture.installed = listOf(VLC)
            fixture.titles.savedMovieDetails[1] = MovieDetails(null, null, null, null, 17_760, null, null, null)
            val viewModel = open(PlayRequest.Movie(1, PlayStart.CHOOSE))
            runCurrent()
            viewModel.onEvent(PlayerEvent.ChoosePlayer(VLC, always = false))
            runCurrent()
            viewModel.onEvent(PlayerEvent.ExternalLaunched)

            fixture.now += 47_000
            viewModel.onEvent(PlayerEvent.ExternalReturned(ExternalResult.Unreported))
            runCurrent()
            viewModel.onEvent(PlayerEvent.ResumeHere)
            runCurrent()

            val saved = fixture.repository.saved.last()
            assertThat(saved.positionMs).isEqualTo(47_000)
            assertThat(saved.durationMs).isEqualTo(17_760_000)
            assertThat(ResumeRules.progress(saved)).isGreaterThan(0f)
        }

    @Test
    fun `always using a player makes it the default`() =
        runTest {
            fixture.installed = listOf(VLC)
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            fixture.playing(durationMs = 7_200_000, positionMs = 600_000)
            runCurrent()
            viewModel.onEvent(PlayerEvent.OpenChooser)
            runCurrent()
            // The start shown is the position when the chooser opened: it does not tick with the picture.
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Chooser(listOf(VLC), null, 600_000))
            viewModel.onEvent(PlayerEvent.ChoosePlayer(VLC, always = true))
            runCurrent()
            assertThat(fixture.repository.preferences.value.defaultPlayerPackage).isEqualTo(VLC.packageName)
            // Kept for the sheets' « Lecteur : VLC » button.
            assertThat(fixture.repository.preferences.value.defaultPlayerLabel).isEqualTo(VLC.label)
        }

    @Test
    fun `controls appear on a key and hide after 5 s`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            viewModel.onEvent(PlayerEvent.KeyPressed)
            runCurrent()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Controls)
            advanceTimeBy(4_000)
            viewModel.onEvent(PlayerEvent.KeyPressed)
            advanceTimeBy(4_000)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Controls)
            advanceTimeBy(1_100)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
        }

    @Test
    fun `with an error on screen, one press of Back leaves even if the controls were open`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            viewModel.onEvent(PlayerEvent.KeyPressed)
            engine.state.value =
                engine.state.value.copy(status = PlayerStatus.ERROR, error = PlayerError.REFUSED, httpCode = 503)
            runCurrent()
            assertThat(viewModel.uiState.value.problem).isEqualTo(PlayerProblem.REFUSED)
            assertThat(viewModel.uiState.value.problemCode).isEqualTo(503)

            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.exit).isTrue()
        }

    @Test
    fun `« Lire avec… » from an error shows the chooser, and Back from it shows the error again`() =
        runTest {
            fixture.installed = listOf(VLC)
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            engine.state.value = engine.state.value.copy(status = PlayerStatus.ERROR, error = PlayerError.UNSUPPORTED)
            runCurrent()

            viewModel.onEvent(PlayerEvent.OpenChooser)
            runCurrent()
            assertThat(viewModel.uiState.value.overlay).isInstanceOf(PlayerOverlay.Chooser::class.java)
            assertThat(viewModel.uiState.value.problem).isNull()

            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.exit).isFalse()
            assertThat(viewModel.uiState.value.problem).isEqualTo(PlayerProblem.UNSUPPORTED)

            viewModel.onEvent(PlayerEvent.OpenChooser)
            viewModel.onEvent(PlayerEvent.ChoosePlayer(VLC, always = false))
            runCurrent()
            assertThat(
                viewModel.uiState.value.externalLaunch
                    ?.app,
            ).isEqualTo(VLC)
        }

    @Test
    fun `Back closes the settings bubble on the controls, then hides them, then leaves`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            viewModel.onEvent(PlayerEvent.KeyPressed)
            viewModel.onEvent(PlayerEvent.OpenSettings(SettingsSection.SPEED))
            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Controls)
            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.exit).isTrue()
            assertThat(engine.stopped).isEqualTo(1)
        }

    @Test
    fun `a choice in the bubble applies and closes it on the controls, which hide 5 s later`() =
        runTest {
            val viewModel = open(PlayRequest.Movie(1, PlayStart.BEGINNING))
            viewModel.onEvent(PlayerEvent.KeyPressed)
            advanceTimeBy(4_000)
            viewModel.onEvent(PlayerEvent.OpenSettings(SettingsSection.SPEED))
            // The controls stay while the bubble is open, past their 5 s.
            advanceTimeBy(3_000)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Settings(SettingsSection.SPEED))

            viewModel.onEvent(PlayerEvent.SelectSpeed(1.25f))
            runCurrent()
            assertThat(viewModel.uiState.value.speed).isEqualTo(1.25f)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Controls)
            advanceTimeBy(4_000)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.Controls)
            advanceTimeBy(1_100)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
        }
}
