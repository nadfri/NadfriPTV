package io.github.nadfri.nadfriptv.feature.favorites

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeBrowseRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeFavoritesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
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

    private fun viewModel() = MyListViewModel(browse, favorites)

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
