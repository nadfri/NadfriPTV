package io.github.nadfri.nadfriptv.core.ui

import androidx.paging.PagingData
import androidx.paging.map
import androidx.paging.testing.asSnapshot
import app.cash.turbine.TurbineTestContext
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.domain.browse.BrowseCategory
import io.github.nadfri.nadfriptv.core.domain.browse.VodSelection
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.TitleKind
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import io.github.nadfri.nadfriptv.core.model.VodSort
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeBrowseRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeCatalogSyncController
import io.github.nadfri.nadfriptv.core.testing.repository.FakeFavoritesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeNewTitlesRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeVodRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.coroutines.ContinuationInterceptor

@OptIn(ExperimentalCoroutinesApi::class)
class VodGridViewModelTest {
    // Unconfined, as Paging asks for to read a ViewModel's pages with asSnapshot.
    @get:Rule
    val main = MainDispatcherRule(UnconfinedTestDispatcher())

    private val browse = FakeBrowseRepository()
    private val vod =
        FakeVodRepository(browse).apply {
            categories.value =
                listOf(
                    TestTitles.category(ContentType.MOVIE, "10", "Action HD", 0),
                    TestTitles.category(ContentType.MOVIE, "11", "Action 4K", 1),
                    TestTitles.category(ContentType.MOVIE, "20", "Thriller", 2),
                )
            movies.value =
                listOf(
                    TestTitles.movie(1, "Ligne de fuite", "10", rating = 7.4f, year = 2025),
                    TestTitles.movie(2, "Point de bascule", "11", rating = 0f),
                    TestTitles.movie(3, "Silence radio", "20"),
                )
        }

    /** The Films grid as a feature module declares it. */
    private val favorites = FakeFavoritesRepository()

    private class MoviesGrid(
        browse: FakeBrowseRepository,
        private val vod: FakeVodRepository,
        favorites: FakeFavoritesRepository,
        dispatchers: AppDispatchers,
        sync: FakeCatalogSyncController = FakeCatalogSyncController(),
    ) : VodGridViewModel(
            TitleKind.MOVIE,
            browse,
            vod,
            favorites,
            dispatchers,
            FakeNewTitlesRepository(),
            PageUpdater(browse, sync) { NOW },
        ) {
        /** Where the pages were read: Paging reads and maps each page there too. */
        val readOn = mutableListOf<ContinuationInterceptor?>()

        override fun pages(query: Query): Flow<PagingData<PosterItem>> =
            vod
                .movies(query.playlistId, query.categoryRemoteIds, query.sort)
                .onStart { readOn += currentCoroutineContext()[ContinuationInterceptor] }
                .map { page -> page.map { it.toPoster() } }
    }

    private val sync = FakeCatalogSyncController()

    private fun viewModel(dispatchers: AppDispatchers = AppDispatchers(main.dispatcher, main.dispatcher)) =
        MoviesGrid(browse, vod, favorites, dispatchers, sync)

    @Test
    fun `Mettre a jour updates the films alone and shows when they were last updated`() =
        runTest {
            browse.signIn()
            val model = viewModel()

            model.uiState.test {
                assertThat(awaitLoaded().update).isEqualTo(PageUpdate.Idle(lastSyncAt = 1, now = NOW))

                model.onUpdate()
                runCurrent()
                assertThat(sync.started.single().second).isEqualTo(ContentType.MOVIE)

                sync.status.value = SyncStatus.Running(SyncProgress(movies = TypeProgress.Running(1_200)))
                assertThat(awaitUntil { it.update.busy }.update).isEqualTo(PageUpdate.Running(1_200))
            }
        }

    @Test
    fun `nothing is read before a playlist is active`() =
        runTest {
            val model = viewModel()

            backgroundScope.launch { model.posters.collect {} }
            runCurrent()

            model.uiState.test {
                assertThat(awaitItem().categories).isEmpty()
            }
            assertThat(vod.pageRequests).isEmpty()
        }

    @Test
    fun `provider categories as sent, Nouveautes selected first, a category read with its count`() =
        runTest {
            browse.signIn()
            val model = viewModel()

            model.uiState.test {
                val state = awaitLoaded()

                assertThat(state.categories.map { it.key }.take(3))
                    .containsExactly(BrowseCategory.Favorites.key, BrowseCategory.Recent.key, VodSelection.Newest.key)
                    .inOrder()
                assertThat(
                    state.categories.drop(3).map { it.name },
                ).containsExactly("Action HD", "Action 4K", "Thriller").inOrder()
                assertThat(state.selectedCategory).isEqualTo(VodSelection.Newest.key)
                assertThat(state.sort).isEqualTo(VodSort.NEWEST)

                model.onSelectCategory("10")
                assertThat(awaitUntil { it.selectedName == "Action HD" }.count).isEqualTo(1)
            }
            backgroundScope.launch { model.posters.collect {} }
            runCurrent()
            assertThat(
                vod.pageRequests.single(),
            ).isEqualTo(Triple(ContentType.MOVIE, listOf("10"), VodSort.NEWEST))
        }

    @Test
    fun `choosing a category reads its titles`() =
        runTest {
            browse.signIn()
            val model = viewModel()

            model.uiState.test {
                val thriller = awaitLoaded().categories.last().key
                model.onSelectCategory(thriller)

                assertThat(awaitUntil { it.selectedName == "Thriller" }.count).isEqualTo(1)
            }
            backgroundScope.launch { model.posters.collect {} }
            runCurrent()
            assertThat(vod.pageRequests.last().second).containsExactly("20")
        }

    @Test
    fun `Nouveautes caps the full catalogue independently of the provider sort`() =
        runTest {
            browse.signIn(preferences = UserPreferences(movieSort = VodSort.ALPHABETICAL))
            browse.movies.value =
                (1L..41L).map { id ->
                    TestTitles.movie(id, "Film $id", category = if (id % 2 == 0L) "10" else "20").copy(addedAt = id)
                }
            val model = viewModel()

            model.onSelectCategory(VodSelection.Newest.key)

            val posters = model.posters.take(1).asSnapshot()
            assertThat(posters.map { it.id }).containsExactlyElementsIn(41L downTo 2L).inOrder()
            model.uiState.test {
                assertThat(awaitUntil { it.selectedCategory == VodSelection.Newest.key }.count).isEqualTo(40)
            }
        }

    @Test
    fun `Vus recemment lists the films played lately, latest first, and says when there is none`() =
        runTest {
            browse.signIn()
            val (first, _, third) = vod.movies.value
            browse.recentMovies.value = listOf(third, first)
            val model = viewModel()

            model.onSelectCategory(BrowseCategory.Recent.key)

            val posters = model.posters.take(1).asSnapshot()
            assertThat(posters.map { it.id }).containsExactly(third.id, first.id).inOrder()
            model.uiState.test {
                val shown = awaitUntil { it.selectedCategory == BrowseCategory.Recent.key && it.count == 2 }
                assertThat(shown.recentSelected).isTrue()
                browse.recentMovies.value = emptyList()
                assertThat(awaitUntil { it.count == 0 }.recentSelected).isTrue()
            }
            assertThat(vod.pageRequests).isEmpty()
        }

    @Test
    fun `the last favorite disappears without leaving Favoris, which then says it is empty`() =
        runTest {
            browse.signIn()
            val kept = TestTitles.series(7, "Le Phare")
            favorites.favorites.value = Favorites(movies = listOf(vod.movies.value.first()), series = listOf(kept))
            val model = SeriesGrid(browse, vod, favorites, AppDispatchers(main.dispatcher, main.dispatcher))
            model.onSelectCategory(BrowseCategory.Favorites.key)

            val posters = model.posters.take(1).asSnapshot()
            assertThat(posters.map { it.title }).containsExactly("Le Phare")
            model.uiState.test {
                assertThat(awaitUntil { it.count == 1 }.selectedCategory).isEqualTo(BrowseCategory.Favorites.key)
                favorites.favorites.value = favorites.favorites.value.copy(series = emptyList())
                val empty = awaitUntil { it.count == 0 }
                assertThat(empty.selectedCategory).isEqualTo(BrowseCategory.Favorites.key)
                assertThat(empty.favoritesSelected).isTrue()
            }
            runCurrent()
            assertThat(model.posters.take(1).asSnapshot()).isEmpty()
        }

    @Test
    fun `Nouveau marks what an update brought, new episodes the followed series, without reloading the grid`() =
        runTest {
            browse.signIn()
            vod.categories.value += TestTitles.category(ContentType.SERIES, "30", "Drame", 0)
            val fresh = TestTitles.series(7, "Le Phare", "30").copy(lastModifiedAt = 100L)
            val followed = fresh.copy(id = 8, name = "Terrain vague")
            // Updated by the provider this week, but already there at the last load: not new.
            val touched = fresh.copy(id = 9, name = "La Rive")
            vod.series.value = listOf(fresh, followed, touched)
            val brought = FakeNewTitlesRepository().apply { series.value = setOf(fresh.id, followed.id) }
            val episode = EpisodeKey(season = 2, number = 1)
            val news =
                FakeNewEpisodesRepository().apply {
                    this.followed.value = setOf(followed.id)
                    bySeries.value = mapOf(followed.id to NewEpisodes(setOf(episode), setOf(1), detectedAt = 90L))
                }
            val model =
                SeriesGrid(browse, vod, favorites, AppDispatchers(main.dispatcher, main.dispatcher), news, brought)
            model.onSelectCategory("30")
            val posters = model.posters.take(1).asSnapshot()

            model.uiState.test {
                val shown = awaitLoaded()
                assertThat(shown.selectedName).isEqualTo("Drame")
                assertThat(shown.categories.map { it.key })
                    .containsExactly(
                        BrowseCategory.Favorites.key,
                        BrowseCategory.Recent.key,
                        VodSelection.Newest.key,
                        shown.selectedCategory,
                    ).inOrder()
                assertThat(posters.filter { shown.badges.isNew(it.id) }.map { it.id }).containsExactly(fresh.id)
                assertThat(shown.badges.episodesFor(followed.id)).isEqualTo(NewEpisodesBadge.NewSeason(2))

                news.launched(followed.id, episode)
                val watched = awaitUntil { it.badges.episodesFor(followed.id) == null }
                assertThat(watched.badges.isNew(followed.id)).isFalse()
                assertThat(watched.selectedCategory).isEqualTo(shown.selectedCategory)
                assertThat(vod.pageRequests).hasSize(1)
            }
        }

    @Test
    fun `titles are read and turned into posters off the main thread`() =
        runTest {
            browse.signIn()
            val background = UnconfinedTestDispatcher(testScheduler, name = "default")
            val model = viewModel(AppDispatchers(io = background, default = background))
            model.onSelectCategory("10")

            backgroundScope.launch { model.posters.collect {} }
            runCurrent()

            assertThat(model.readOn).isNotEmpty()
            assertThat(model.readOn.toSet()).containsExactly(background)
        }

    @Test
    fun `the remembered sort is used and a new one is saved`() =
        runTest {
            browse.signIn(preferences = UserPreferences(movieSort = VodSort.ALPHABETICAL))
            val model = viewModel()
            model.onSelectCategory("10")

            model.uiState.test {
                assertThat(awaitLoaded().sort).isEqualTo(VodSort.ALPHABETICAL)

                model.onSelectSort(VodSort.TOP_RATED)

                assertThat(awaitUntil { it.sort == VodSort.TOP_RATED }.sort).isEqualTo(VodSort.TOP_RATED)
            }
            backgroundScope.launch { model.posters.collect {} }
            runCurrent()
            assertThat(vod.pageRequests.last().third).isEqualTo(VodSort.TOP_RATED)
            assertThat(
                browse.session.value
                    ?.preferences
                    ?.seriesSort,
            ).isEqualTo(VodSort.NEWEST)
        }

    private suspend fun TurbineTestContext<VodGridUiState>.awaitLoaded() = awaitUntil { it.selectedName != null }

    private suspend fun TurbineTestContext<VodGridUiState>.awaitUntil(
        done: (VodGridUiState) -> Boolean,
    ): VodGridUiState {
        var state = awaitItem()
        while (!done(state)) state = awaitItem()
        return state
    }

    @Test
    fun `a poster hides a zero rating`() {
        val poster = TestTitles.movie(2, "Point de bascule", rating = 0f, year = 2025).toPoster()

        assertThat(poster.rating).isNull()
        assertThat(poster.year).isEqualTo(2025)
    }

    @Test
    fun `kept movies wear a heart, series kept under the same id do not`() =
        runTest {
            browse.signIn()
            favorites.marked.value = setOf(ContentType.MOVIE to 3L, ContentType.SERIES to 1L)
            val model = viewModel()

            model.uiState.test {
                assertThat(awaitLoaded().favoriteIds).containsExactly(3L)
            }
        }

    private class SeriesGrid(
        browse: FakeBrowseRepository,
        private val vod: FakeVodRepository,
        favorites: FakeFavoritesRepository,
        dispatchers: AppDispatchers,
        news: FakeNewEpisodesRepository = FakeNewEpisodesRepository(),
        fresh: FakeNewTitlesRepository = FakeNewTitlesRepository(),
    ) : VodGridViewModel(
            TitleKind.SERIES,
            browse,
            vod,
            favorites,
            dispatchers,
            fresh,
            PageUpdater(browse, FakeCatalogSyncController()) { NOW },
            news,
        ) {
        override fun pages(query: Query): Flow<PagingData<PosterItem>> =
            vod.series(query.playlistId, query.categoryRemoteIds, query.sort).map { page -> page.map { it.toPoster() } }
    }

    @Test
    fun `series posters know the seasons of the opened series, films have none`() =
        runTest {
            browse.signIn()
            vod.categories.value += TestTitles.category(ContentType.SERIES, "30", "Drame", 0)
            vod.seasonCounts.value = mapOf(7L to 3)
            val dispatchers = AppDispatchers(main.dispatcher, main.dispatcher)

            SeriesGrid(browse, vod, favorites, dispatchers).uiState.test {
                assertThat(awaitUntil { it.seasonCounts.isNotEmpty() }.seasonCounts).containsExactly(7L, 3)
            }
            viewModel().uiState.test {
                assertThat(awaitLoaded().seasonCounts).isEmpty()
            }
        }

    @Test
    fun `film posters show how far each started film was watched, series none`() =
        runTest {
            browse.signIn()
            vod.positions.value =
                listOf(
                    TestTitles.position(ContentType.MOVIE, 1, 1_800_000, 7_200_000),
                    // Barely started, and watched: no bar, as on Home.
                    TestTitles.position(ContentType.MOVIE, 2, 10_000, 7_200_000),
                    TestTitles.position(ContentType.MOVIE, 3, 7_000_000, 7_200_000),
                )
            val dispatchers = AppDispatchers(main.dispatcher, main.dispatcher)

            viewModel().uiState.test {
                assertThat(awaitUntil { it.progress.isNotEmpty() }.progress).containsExactly(1L, 0.25f)
            }
            vod.categories.value += TestTitles.category(ContentType.SERIES, "30", "Drame", 0)
            SeriesGrid(browse, vod, favorites, dispatchers).uiState.test {
                assertThat(awaitLoaded().progress).isEmpty()
            }
        }
}

private const val NOW = 1_000_000L
