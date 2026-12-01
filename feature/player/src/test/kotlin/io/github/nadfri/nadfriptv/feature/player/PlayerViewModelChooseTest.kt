package io.github.nadfri.nadfriptv.feature.player

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import io.github.nadfri.nadfriptv.feature.player.PlayerTestFixture.Companion.VLC
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** « Lire avec… » from a sheet: the chooser comes before anything plays. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelChooseTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val fixture = PlayerTestFixture()
    private val engine = fixture.engine

    private suspend fun TestScope.open(): PlayerViewModel {
        fixture.installed = listOf(VLC)
        fixture.repository.setDefaultPlayer(VLC.packageName)
        fixture.titles.positions.value = listOf(TestTitles.position(ContentType.MOVIE, 1, 2_832_000, 7_443_000))
        val viewModel = fixture.viewModel(PlayRequest.Movie(1, PlayStart.CHOOSE))
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `the chooser opens first, even with a default player, keeps the choice, and nothing plays`() =
        runTest {
            val viewModel = open()
            assertThat(
                viewModel.uiState.value.overlay,
            ).isEqualTo(PlayerOverlay.Chooser(listOf(VLC), VLC.packageName, 2_832_000, remember = true))
            assertThat(viewModel.uiState.value.externalLaunch).isNull()
            assertThat(engine.opened).isEmpty()
        }

    @Test
    fun `the chosen player opens where the user stopped`() =
        runTest {
            val viewModel = open()
            viewModel.onEvent(PlayerEvent.ChoosePlayer(VLC, always = false))
            runCurrent()
            assertThat(
                viewModel.uiState.value.externalLaunch
                    ?.startMs,
            ).isEqualTo(2_832_000)
        }

    @Test
    fun `the built-in player plays from where the user stopped`() =
        runTest {
            val viewModel = open()
            viewModel.onEvent(PlayerEvent.ChoosePlayer(null, always = false))
            runCurrent()
            assertThat(engine.opened.single().startMs).isEqualTo(2_832_000)
            assertThat(viewModel.uiState.value.overlay).isEqualTo(PlayerOverlay.None)
        }

    @Test
    fun `Back from the chooser returns to the sheet without touching the saved position`() =
        runTest {
            val viewModel = open()
            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.exit).isTrue()
            assertThat(fixture.repository.saved).isEmpty()
        }
}
