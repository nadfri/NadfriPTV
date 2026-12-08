package io.github.nadfri.nadfriptv.feature.home

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeBrowseRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeFavoritesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewTitlesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeVodRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SeeAllViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(UnconfinedTestDispatcher())

    private val browse = FakeBrowseRepository()
    private val vod = FakeVodRepository(browse)
    private val favorites = FakeFavoritesRepository()

    private fun viewModel(ranking: TitleRanking) =
        SeeAllViewModel(
            ranking,
            ContentType.MOVIE,
            browse,
            vod,
            favorites,
            AppDispatchers(main.dispatcher, main.dispatcher),
            FakeNewEpisodesRepository(),
            FakeNewTitlesRepository(),
        )

    @Test
    fun `nothing is read before a playlist is active`() =
        runTest {
            val model = viewModel(TitleRanking.NEWEST)

            backgroundScope.launch { model.posters.collect {} }
            runCurrent()

            assertThat(vod.allRequests).isEmpty()
        }

    @Test
    fun `films of the row's ranking first, then the series tab reads series in the same ranking`() =
        runTest {
            browse.signIn()
            val model = viewModel(TitleRanking.TOP_RATED)
            backgroundScope.launch { model.posters.collect {} }
            runCurrent()

            model.uiState.test {
                assertThat(expectMostRecentItem().type).isEqualTo(ContentType.MOVIE)
                model.onSelectType(ContentType.SERIES)
                assertThat(awaitItem().type).isEqualTo(ContentType.SERIES)
            }
            runCurrent()

            assertThat(vod.allRequests)
                .containsExactly(
                    ContentType.MOVIE to TitleRanking.TOP_RATED,
                    ContentType.SERIES to TitleRanking.TOP_RATED,
                ).inOrder()
        }

    @Test
    fun `kept films carry their heart on the page`() =
        runTest {
            browse.signIn()
            favorites.marked.value = setOf(ContentType.MOVIE to 4L)
            val model = viewModel(TitleRanking.NEWEST)

            model.uiState.test {
                assertThat(expectMostRecentItem().marks.favoriteIds).containsExactly(4L)
            }
        }

    @Test
    fun `see all of the new titles lists the newest ones only, as Nouveautes does, not the whole catalogue`() =
        runTest {
            browse.signIn()
            browse.movies.value = (1L..45L).map { TestTitles.movie(it, "Film $it").copy(addedAt = it) }
            val model = viewModel(TitleRanking.NEWEST)

            val posters = model.posters.take(1).asSnapshot()

            assertThat(posters.map { it.id }).containsExactlyElementsIn(45L downTo 6L).inOrder()
            assertThat(vod.allRequests).isEmpty()
        }
}
