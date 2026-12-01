package io.github.nadfri.nadfriptv.feature.movies.sheet

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeFavoritesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakePlayerRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeTitleRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MovieSheetViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(UnconfinedTestDispatcher())

    private val titles =
        FakeTitleRepository().apply {
            movies.value =
                listOf(
                    TestTitles.movie(1, "Ligne de fuite", "10", rating = 7.4f, year = 2025),
                    TestTitles.movie(2, "Point de bascule", "10"),
                    TestTitles.movie(3, "Silence radio", "20"),
                )
        }
    private val favorites = FakeFavoritesRepository()
    private val player = FakePlayerRepository()

    private fun viewModel(id: Long = 1) = MovieSheetViewModel(id, titles, favorites, player)

    private val details =
        MovieDetails(
            plot = "Une fuite à travers la ville.",
            genre = "Thriller",
            director = "A. Martin",
            cast = "B. Durand, C. Petit",
            durationSeconds = 7_200,
            backdropUrl = "http://example.test/b.jpg",
            trailerYoutubeId = null,
            tmdbId = null,
        )

    @Test
    fun `the sheet shows the movie, the provider's details and movies of the same category`() =
        runTest {
            titles.movieDetails = details
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.title).isEqualTo("Ligne de fuite")
                assertThat(state.plot).isEqualTo("Une fuite à travers la ville.")
                assertThat(state.durationMs).isEqualTo(7_200_000L)
                assertThat(state.similar.map { it.id }).containsExactly(2L)
            }
        }

    @Test
    fun `the provider's tags around the name become badges and the year`() =
        runTest {
            titles.movies.value = listOf(TestTitles.movie(1, "FR ★ Ligne de fuite - 2025 [4K]", "10"))
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.title).isEqualTo("Ligne de fuite")
                assertThat(state.year).isEqualTo(2025)
                assertThat(state.badges).containsExactly("FR", "4K").inOrder()
            }
        }

    @Test
    fun `without network the sheet keeps what the catalogue knows`() =
        runTest {
            titles.failure = IOException("offline")
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.loading).isFalse()
                assertThat(state.title).isEqualTo("Ligne de fuite")
                assertThat(state.plot).isNull()
            }
        }

    @Test
    fun `a movie opened before shows its backdrop at once, then the provider's fresh sheet`() =
        runTest {
            titles.savedMovieDetails[1] = details
            titles.movieDetails = details.copy(backdropUrl = "http://example.test/new.jpg")
            val answer = CompletableDeferred<Unit>()
            titles.answer = answer
            viewModel().uiState.test {
                assertThat(expectMostRecentItem().backdropUrl).isEqualTo("http://example.test/b.jpg")
                answer.complete(Unit)
                assertThat(expectMostRecentItem().backdropUrl).isEqualTo("http://example.test/new.jpg")
            }
            assertThat(titles.savedMovieDetails[1]?.backdropUrl).isEqualTo("http://example.test/new.jpg")
        }

    @Test
    fun `without network a movie opened before keeps its sheet`() =
        runTest {
            titles.savedMovieDetails[1] = details
            titles.failure = IOException("offline")
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertThat(state.plot).isEqualTo("Une fuite à travers la ville.")
                assertThat(state.backdropUrl).isEqualTo("http://example.test/b.jpg")
            }
        }

    @Test
    fun `a movie started earlier offers to resume where it stopped`() =
        runTest {
            titles.positions.value = listOf(TestTitles.position(ContentType.MOVIE, 1, 1_800_000, 7_200_000))
            viewModel().uiState.test {
                val resume = expectMostRecentItem().resume
                assertThat(resume?.positionMs).isEqualTo(1_800_000L)
                assertThat(resume?.remainingMs).isEqualTo(5_400_000L)
            }
        }

    @Test
    fun `a position saved without duration (VLC) takes the sheet's, or says nothing of what is left`() =
        runTest {
            titles.positions.value = listOf(TestTitles.position(ContentType.MOVIE, 1, 47_000, 0))
            viewModel().uiState.test {
                assertThat(expectMostRecentItem().resume?.remainingMs).isNull()
            }
            titles.movieDetails = details.copy(durationSeconds = 6_000)
            viewModel().uiState.test {
                assertThat(expectMostRecentItem().resume?.remainingMs).isEqualTo(5_953_000L)
            }
        }

    @Test
    fun `a movie the provider removed says so`() =
        runTest {
            viewModel(id = 99).uiState.test {
                assertThat(expectMostRecentItem().missing).isTrue()
            }
        }

    @Test
    fun `the list button adds the movie to Favoris, then removes it`() =
        runTest {
            val model = viewModel()
            model.uiState.test {
                model.onToggleFavorite()
                assertThat(expectMostRecentItem().favorite).isTrue()
                model.onToggleFavorite()
                assertThat(expectMostRecentItem().favorite).isFalse()
            }
        }

    @Test
    fun `the Lecteur button names the player chosen for every title, none for the built-in one`() =
        runTest {
            viewModel().uiState.test {
                assertThat(expectMostRecentItem().playerName).isNull()
                player.setDefaultPlayer("org.videolan.vlc", "VLC")
                assertThat(expectMostRecentItem().playerName).isEqualTo("VLC")
                player.setDefaultPlayer(null)
                assertThat(expectMostRecentItem().playerName).isNull()
            }
        }
}
