package io.github.nadfri.nadfriptv.feature.epg

import app.cash.turbine.TurbineTestContext
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.feature.epg.FakeGuideBrowse.Companion.category
import io.github.nadfri.nadfriptv.feature.epg.FakeGuideBrowse.Companion.channel
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.util.TimeZone

class GuideViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val browse =
        FakeGuideBrowse().apply {
            session.value =
                BrowseSession(Playlist(1, "Salon", PlaylistKind.XTREAM, 1), UserPreferences(activePlaylistId = 1))
            categories.value = listOf(category("10", "Info", 0), category("20", "Sport", 1))
            channels.value = listOf(channel(1, "Info 24", "10", epg = "info.fr"), channel(2, "Sans guide", "10"))
            programs.value =
                listOf(
                    EpgProgram("info.fr", HALF_HOUR_START - 60 * MINUTE, HALF_HOUR_START, "Avant", null),
                    EpgProgram("info.fr", HALF_HOUR_START, HALF_HOUR_START + 60 * MINUTE, "Journal", "L'essentiel"),
                    EpgProgram("info.fr", HALF_HOUR_START + 60 * MINUTE, HALF_HOUR_START + 4 * HOUR, "Film", null),
                )
        }

    private fun viewModel() = GuideViewModel(browse, AppDispatchers(main.dispatcher, main.dispatcher)) { NOW }

    @Test
    fun `the window starts half an hour before now and places the programmes`() =
        runTest {
            viewModel().uiState.test {
                val state =
                    awaitUntil {
                        it.rows
                            .firstOrNull()
                            ?.programs
                            ?.isNotEmpty() == true
                    }

                assertThat(state.window.start).isEqualTo(HALF_HOUR_START - 30 * MINUTE)
                assertThat(state.window.span).isEqualTo(150 * MINUTE)
                assertThat(state.nowLine).isWithin(0.001f).of(40f / 150f)
                val info = state.rows.first()
                assertThat(info.programs.map { it.title }).containsExactly("Avant", "Journal", "Film").inOrder()
                assertThat(info.programs[1].left).isWithin(0.001f).of(30f / 150f)
                assertThat(info.programs[1].width).isWithin(0.001f).of(60f / 150f)
                assertThat(state.rows[1].programs).isEmpty()
                assertThat(state.canGoBack).isFalse()
                assertThat(state.canGoForward).isTrue()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a focus move details the programme without rebuilding the rows`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val first =
                    awaitUntil {
                        it.rows
                            .firstOrNull()
                            ?.programs
                            ?.isNotEmpty() == true
                    }
                viewModel.onFocusProgram(first.rows[0].programs[1].key)
                val focused = awaitUntil { it.focused != null }
                assertThat(focused.rows).isSameInstanceAs(first.rows)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `shifting moves by half hours, never before now, and the focused programme is detailed`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val first =
                    awaitUntil {
                        it.rows
                            .firstOrNull()
                            ?.programs
                            ?.isNotEmpty() == true
                    }
                viewModel.onFocusProgram(first.rows[0].programs[1].key)
                val focused = awaitUntil { it.focused != null }.focused
                assertThat(focused?.channelName).isEqualTo("Info 24")
                assertThat(focused?.program?.description).isEqualTo("L'essentiel")

                viewModel.onShift(1)
                val later = awaitUntil { it.window.start == first.window.start + 30 * MINUTE }
                assertThat(later.canGoBack).isTrue()
                assertThat(later.rows[0].programs.map { it.title }).containsExactly("Journal", "Film").inOrder()

                viewModel.onShift(-5)
                assertThat(awaitUntil { it.window.start == first.window.start }.canGoBack).isFalse()
                cancelAndIgnoreRemainingEvents()
            }
            assertThat(browse.guideWindows.map { it.first }).contains(HALF_HOUR_START)
        }

    @Test
    fun `a day tab shows the same time of day, days later`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val today = awaitUntil { !it.loading }
                viewModel.onSelectDay(2)
                val later = awaitUntil { it.window.start != today.window.start }
                assertThat(later.window.start - today.window.start).isEqualTo(2 * 24 * HOUR)
                assertThat(dayIndex(NOW, later.window.start, TimeZone.getTimeZone("UTC"))).isEqualTo(2)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `day index counts local midnights`() {
        val paris = TimeZone.getTimeZone("Europe/Paris")
        val utcEvening = 20 * HOUR

        assertThat(dayIndex(utcEvening, utcEvening + 3 * HOUR, TimeZone.getTimeZone("UTC"))).isEqualTo(0)
        // 23:00 in Paris already; three hours later is tomorrow there.
        assertThat(dayIndex(22 * HOUR, 25 * HOUR, paris)).isEqualTo(1)
    }

    private suspend fun TurbineTestContext<GuideUiState>.awaitUntil(done: (GuideUiState) -> Boolean): GuideUiState {
        var state = awaitItem()
        while (!done(state)) state = awaitItem()
        return state
    }

    private companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE

        /** 21:00 UTC on some day; now is 21:10. */
        const val HALF_HOUR_START = 400_000 * HOUR + 21 * HOUR
        const val NOW = HALF_HOUR_START + 10 * MINUTE
    }
}
