package io.github.nadfri.nadfriptv.feature.series.sheet

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.SeriesDetails
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeFavoritesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakePlayerRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeTitleRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import io.github.nadfri.nadfriptv.core.ui.player.PlayerChoice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SeriesSheetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(UnconfinedTestDispatcher())

    private val titles =
        FakeTitleRepository().apply {
            series.value = listOf(TestTitles.series(1, "Les Veilleurs", rating = 8.1f, year = 2023))
            episodes.value =
                listOf(
                    TestTitles.episode(11, 1, season = 1, number = 1),
                    TestTitles.episode(12, 1, season = 1, number = 2),
                    TestTitles.episode(21, 1, season = 2, number = 1),
                    TestTitles.episode(22, 1, season = 2, number = 2),
                    TestTitles.episode(23, 1, season = 2, number = 3),
                )
        }
    private val favorites = FakeFavoritesRepository()
    private val player = FakePlayerRepository()

    private val newEpisodes = FakeNewEpisodesRepository()

    private val dispatchers = AppDispatchers(main.dispatcher, main.dispatcher)

    private fun viewModel(id: Long = 1) =
        SeriesSheetViewModel(id, titles, favorites, player, newEpisodes, { listOf(VLC_APP) }, dispatchers)

    @Test
    fun `the sheet says what came out, dots its season and opens on it`() =
        runTest {
            titles.positions.value = listOf(TestTitles.position(ContentType.SERIES, 11, 600_000, 3_000_000, 1))
            newEpisodes.bySeries.value =
                mapOf(1L to NewEpisodes(setOf(EpisodeKey(2, 3)), seasonsKnownBefore = setOf(1, 2), detectedAt = 0))
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.newEpisodes).isEqualTo(NewEpisodesBadge.OneEpisode(EpisodeKey(2, 3)))
                assertThat(
                    state.seasons.map { it.number to it.hasNew },
                ).containsExactly(1 to false, 2 to true).inOrder()
            }
        }

    @Test
    fun `a first opening says the summary is coming until the provider answers`() =
        runTest {
            titles.seriesDetails = SeriesDetails("Un phare, l'hiver.", "Drame", null, null, null)
            val answer = CompletableDeferred<Unit>()
            titles.answer = answer
            viewModel().uiState.test {
                val waiting = expectMostRecentItem()
                assertThat(waiting.detailsLoading).isTrue()
                assertThat(waiting.plot).isNull()
                answer.complete(Unit)
                val ready = expectMostRecentItem()
                assertThat(ready.detailsLoading).isFalse()
                assertThat(ready.plot).isEqualTo("Un phare, l'hiver.")
            }
        }

    @Test
    fun `a series opened before shows its kept summary without waiting`() =
        runTest {
            titles.savedSeriesDetails[1] = SeriesDetails("Un phare, l'hiver.", "Drame", null, null, null)
            titles.answer = CompletableDeferred()
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.detailsLoading).isFalse()
                assertThat(state.plot).isEqualTo("Un phare, l'hiver.")
            }
        }

    @Test
    fun `opening the sheet asks the provider for the episodes and shows its summary`() =
        runTest {
            titles.seriesDetails = SeriesDetails("Un phare, l'hiver.", "Drame", null, null, null)
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(titles.refreshed).containsExactly(1L)
                assertThat(state.plot).isEqualTo("Un phare, l'hiver.")
                assertThat(state.seasons.map { it.number to it.episodeCount }).containsExactly(1 to 2, 2 to 3).inOrder()
            }
        }

    @Test
    fun `the sheet offers the trailer the provider knows, and none when it is blank`() =
        runTest {
            titles.seriesDetails = SeriesDetails("Un phare.", null, null, null, null, trailerYoutubeId = "abc123")
            viewModel().uiState.test {
                assertThat(expectMostRecentItem().trailerId).isEqualTo("abc123")
            }
            titles.seriesDetails = SeriesDetails("Un phare.", null, null, null, null, trailerYoutubeId = " ")
            viewModel().uiState.test {
                assertThat(expectMostRecentItem().trailerId).isNull()
            }
        }

    @Test
    fun `the provider's tags leave the series and episode names`() =
        runTest {
            titles.series.value = listOf(TestTitles.series(1, "FR ★ Les Veilleurs [HD]", year = 2023))
            titles.episodes.value =
                listOf(
                    TestTitles.episode(11, 1, season = 1, number = 1, title = "FR ★ Les Veilleurs - S01E01 - Le phare"),
                )
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.title).isEqualTo("Les Veilleurs")
                assertThat(state.badges).containsExactly("FR", "HD").inOrder()
                assertThat(state.episodes.single().title).isEqualTo("Le phare")
            }
        }

    @Test
    fun `an episode keeps its still and its summary, a blank one is left out`() =
        runTest {
            titles.series.value = listOf(TestTitles.series(1, "Les Veilleurs"))
            titles.episodes.value =
                listOf(
                    TestTitles
                        .episode(11, 1, 1, 1)
                        .copy(plot = "Une nuit de garde.", imageUrl = "http://img.test/11.jpg"),
                    TestTitles.episode(12, 1, 1, 2).copy(plot = "  "),
                )
            viewModel().uiState.test {
                val (first, second) = expectMostRecentItem().episodes
                assertThat(first.plot).isEqualTo("Une nuit de garde.")
                assertThat(first.imageUrl).isEqualTo("http://img.test/11.jpg")
                assertThat(second.plot).isNull()
            }
        }

    @Test
    fun `a new series starts at the first episode of the first season`() =
        runTest {
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.selectedSeason).isEqualTo(1)
                assertThat(state.play).isEqualTo(SeriesPlay(11, 1, 1, resumable = false, started = false))
            }
        }

    @Test
    fun `a series under way opens on the season of the episode to resume`() =
        runTest {
            titles.positions.value = listOf(TestTitles.position(ContentType.SERIES, 22, 600_000, 3_000_000))
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.selectedSeason).isEqualTo(2)
                assertThat(state.play).isEqualTo(SeriesPlay(22, 2, 2, resumable = true, started = true))
                val episode = state.episodes.single { it.id == 22L }
                assertThat(episode.remainingMs).isEqualTo(2_400_000L)
            }
        }

    @Test
    fun `a watched episode leads to the next one and shows as watched`() =
        runTest {
            titles.positions.value = listOf(TestTitles.position(ContentType.SERIES, 12, 2_990_000, 3_000_000))
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.play).isEqualTo(SeriesPlay(21, 2, 1, resumable = false, started = true))
                assertThat(state.selectedSeason).isEqualTo(2)
            }
        }

    @Test
    fun `choosing a season shows its episodes`() =
        runTest {
            val model = viewModel()
            model.uiState.test {
                model.onSelectSeason(2)
                assertThat(expectMostRecentItem().episodes.map { it.number }).containsExactly(1, 2, 3).inOrder()
            }
        }

    @Test
    fun `offline, the known episodes stay`() =
        runTest {
            titles.failure = IOException("offline")
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.episodesLoading).isFalse()
                assertThat(state.episodes).hasSize(2)
            }
        }

    @Test
    fun `a series opened before shows its backdrop while the provider is asked again`() =
        runTest {
            titles.savedSeriesDetails[1] =
                SeriesDetails("Un phare, l'hiver.", null, null, null, "http://example.test/b.jpg")
            titles.seriesDetails = SeriesDetails("Un phare, l'hiver.", null, null, null, "http://example.test/new.jpg")
            val answer = CompletableDeferred<Unit>()
            titles.answer = answer
            viewModel().uiState.test {
                val waiting = expectMostRecentItem()
                assertThat(waiting.backdropUrl).isEqualTo("http://example.test/b.jpg")
                answer.complete(Unit)
                assertThat(expectMostRecentItem().backdropUrl).isEqualTo("http://example.test/new.jpg")
            }
        }

    @Test
    fun `offline, a series opened before keeps its sheet`() =
        runTest {
            titles.savedSeriesDetails[1] =
                SeriesDetails("Un phare, l'hiver.", null, null, null, "http://example.test/b.jpg")
            titles.failure = IOException("offline")
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.plot).isEqualTo("Un phare, l'hiver.")
                assertThat(state.backdropUrl).isEqualTo("http://example.test/b.jpg")
            }
        }

    @Test
    fun `the list button adds the series to Favoris`() =
        runTest {
            val model = viewModel()
            model.uiState.test {
                model.onToggleFavorite()
                assertThat(expectMostRecentItem().favorite).isTrue()
            }
        }

    @Test
    fun `choosing a player only remembers it, the button then names it`() =
        runTest {
            val model = viewModel()
            model.uiState.test {
                assertThat(expectMostRecentItem().player.name).isNull()
                model.onOpenPlayers()
                assertThat(expectMostRecentItem().player.choices).containsExactly(VLC)

                model.onChoosePlayer(VLC)
                val chosen = expectMostRecentItem().player
                assertThat(chosen.choices).isNull()
                assertThat(chosen.name).isEqualTo("VLC")
                assertThat(chosen.packageName).isEqualTo("org.videolan.vlc")

                model.onOpenPlayers()
                model.onChoosePlayer(null)
                assertThat(expectMostRecentItem().player.name).isNull()
            }
        }

    private companion object {
        val VLC_APP = ExternalPlayerApp("org.videolan.vlc", "VLC")
        val VLC = PlayerChoice("org.videolan.vlc", "VLC")
    }
}
