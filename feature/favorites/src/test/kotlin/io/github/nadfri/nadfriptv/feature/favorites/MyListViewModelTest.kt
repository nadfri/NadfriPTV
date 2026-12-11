package io.github.nadfri.nadfriptv.feature.favorites

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeBrowseRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeFavoritesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import io.github.nadfri.nadfriptv.core.ui.NameMarks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MyListViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(UnconfinedTestDispatcher())

    private val browse = FakeBrowseRepository().apply { signIn() }
    private val movie = TestTitles.movie(1, "Ligne de fuite")
    private val series = TestTitles.series(2, "Les Veilleurs")
    private val favorites =
        FakeFavoritesRepository().apply {
            this.favorites.value = Favorites(movies = listOf(movie), series = listOf(series))
            history.value =
                listOf(
                    HistoryEntry.MovieEntry(movie, TestTitles.position(ContentType.MOVIE, 1, 600_000, 6_000_000, 2)),
                    HistoryEntry.EpisodeEntry(
                        series,
                        TestTitles.episode(21, 2, season = 2, number = 4),
                        TestTitles.position(ContentType.SERIES, 21, 2_990_000, 3_000_000, 3),
                    ),
                )
        }

    private val newEpisodes = FakeNewEpisodesRepository()

    private fun viewModel() = MyListViewModel(browse, favorites, newEpisodes)

    @Test
    fun `a kept series wears what came out since, a movie under the same id does not`() =
        runTest {
            val fresh = NewEpisodes(setOf(EpisodeKey(3, 1)), seasonsKnownBefore = setOf(1, 2), detectedAt = 0)
            newEpisodes.series.value = listOf(series, TestTitles.series(1, "Homonyme"))
            newEpisodes.bySeries.value = mapOf(2L to fresh, 1L to fresh)

            viewModel().uiState.test {
                val badges = expectMostRecentItem().favorites.associate { it.target to it.newEpisodes }
                assertThat(badges)
                    .containsExactly(MyListTarget.Series(2), NewEpisodesBadge.NewSeason(3), MyListTarget.Movie(1), null)
            }
        }

    @Test
    fun `the list shows kept series and movies, then what was played, latest first`() =
        runTest {
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.favorites.map { it.target })
                    .containsExactly(MyListTarget.Series(2), MyListTarget.Movie(1))
                    .inOrder()
                val (episode, film) = state.history
                assertThat(episode.episode).isEqualTo(2 to 4)
                assertThat(episode.watched).isTrue()
                assertThat(film.resumeAtMs).isEqualTo(600_000L)
                assertThat(film.remainingMs).isEqualTo(5_400_000L)
            }
        }

    @Test
    fun `kept series with news come first, most recent news first, with the episode to watch`() =
        runTest {
            val started = TestTitles.series(5, "Haute mer")
            val quiet = TestTitles.series(6, "Calme plat")
            favorites.favorites.value = Favorites(movies = listOf(movie), series = listOf(quiet, series, started))
            newEpisodes.series.value = listOf(series, started)
            newEpisodes.bySeries.value =
                mapOf(
                    2L to NewEpisodes(setOf(EpisodeKey(3, 2), EpisodeKey(3, 1)), setOf(1, 2), detectedAt = 1),
                    5L to NewEpisodes(setOf(EpisodeKey(1, 9)), setOf(1), detectedAt = 2),
                )
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.favorites.map { it.target to it.next })
                    .containsExactly(
                        MyListTarget.Series(5) to (1 to 9),
                        MyListTarget.Series(2) to (3 to 1),
                        MyListTarget.Series(6) to null,
                        MyListTarget.Movie(1) to null,
                    ).inOrder()
                assertThat(state.history).isNotEmpty()
            }
        }

    @Test
    fun `kept and played titles carry the quality and language of the provider's name, like the grids`() =
        runTest {
            val foreign = TestTitles.movie(1, "TR ★ Ligne de fuite [FHD]")
            favorites.favorites.value = Favorites(movies = listOf(foreign))
            favorites.history.value =
                listOf(
                    HistoryEntry.MovieEntry(foreign, TestTitles.position(ContentType.MOVIE, 1, 600_000, 6_000_000, 2)),
                )

            viewModel().uiState.test {
                val state = expectMostRecentItem()
                val marks = NameMarks(listOf("FHD"), "TR")
                assertThat(state.favorites.single().marks).isEqualTo(marks)
                assertThat(state.history.single().marks).isEqualTo(marks)
            }
        }

    @Test
    fun `the Films filter keeps only movies`() =
        runTest {
            val model = viewModel()
            model.uiState.test {
                model.onSelectFilter(MyListFilter.MOVIES)
                val state = expectMostRecentItem()
                assertThat(state.favorites.map { it.target }).containsExactly(MyListTarget.Movie(1))
                assertThat(state.history.map { it.target }).containsExactly(MyListTarget.Movie(1))
            }
        }

    @Test
    fun `without an active playlist the list is empty`() =
        runTest {
            browse.session.value = null
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.loading).isFalse()
                assertThat(state.favorites).isEmpty()
            }
        }
}
