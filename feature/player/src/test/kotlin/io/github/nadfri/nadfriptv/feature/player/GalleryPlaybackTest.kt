package io.github.nadfri.nadfriptv.feature.player

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryPlaybackTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val fixture = PlayerTestFixture()
    private val engine = fixture.engine

    private fun TestScope.open(request: PlayRequest? = null): PlayerViewModel {
        val viewModel = fixture.viewModel(request)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `a stalled live start ends with a recoverable error rather than an endless loader`() =
        runTest {
            val viewModel = open(PlayRequest.Channel(20))

            advanceTimeBy(9_000)
            assertThat(viewModel.uiState.value.problem).isNull()
            advanceTimeBy(1_001)
            assertThat(viewModel.uiState.value.problem).isEqualTo(PlayerProblem.LIVE_TIMEOUT)
            assertThat(engine.stopped).isEqualTo(1)

            viewModel.onEvent(PlayerEvent.Retry)
            runCurrent()
            assertThat(viewModel.uiState.value.problem).isNull()
            assertThat(engine.opened).hasSize(2)
        }

    @Test
    fun `returning to the gallery keeps its stream open but leaving the gallery stops it`() =
        runTest {
            val viewModel = open()
            assertThat(engine.opened).isEmpty()

            viewModel.onEvent(PlayerEvent.StartPreview(20))
            runCurrent()
            engine.state.value = engine.state.value.copy(status = PlayerStatus.READY, playing = true, hasStarted = true)
            runCurrent()

            viewModel.onEvent(PlayerEvent.Back)
            runCurrent()
            assertThat(viewModel.uiState.value.exit).isTrue()
            viewModel.onEvent(PlayerEvent.PreviewRestored)
            runCurrent()
            assertThat(viewModel.uiState.value.channelId).isEqualTo(20)
            assertThat(viewModel.uiState.value.playing).isTrue()
            assertThat(engine.opened).hasSize(1)

            viewModel.onEvent(PlayerEvent.ClosePreview)
            runCurrent()
            assertThat(viewModel.uiState.value.channelId).isNull()
            assertThat(engine.stopped).isEqualTo(1)
        }
}
