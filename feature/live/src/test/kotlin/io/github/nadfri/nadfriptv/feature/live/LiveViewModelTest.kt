package io.github.nadfri.nadfriptv.feature.live

import app.cash.turbine.TurbineTestContext
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.data.repository.BrowseSession
import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeCatalogSyncController
import io.github.nadfri.nadfriptv.core.testing.repository.FakeFavoritesRepository
import io.github.nadfri.nadfriptv.feature.live.FakeLiveBrowse.Companion.category
import io.github.nadfri.nadfriptv.feature.live.FakeLiveBrowse.Companion.channel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class LiveViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val browse =
        FakeLiveBrowse().apply {
            session.value =
                BrowseSession(
                    Playlist(1, "Salon", PlaylistKind.XTREAM, lastSyncAt = 1),
                    UserPreferences(preferredQuality = Quality.FHD, activePlaylistId = 1),
                )
            categories.value =
                listOf(category("10", "Sport HD", 0), category("11", "Sport FHD", 1), category("20", "Info", 2))
            channels.value =
                listOf(
                    channel(1, "Stade 1 HD", "10", epg = "stade1.fr"),
                    channel(2, "Stade 1 FHD", "11", epg = "stade1.fr"),
                    channel(3, "Arena HD", "10"),
                    channel(4, "Info 24", "20"),
                )
            programs.value =
                listOf(
                    EpgProgram("stade1.fr", NOW - 10 * MINUTE, NOW + 30 * MINUTE, "Demi-finale", "Retour"),
                    EpgProgram("stade1.fr", NOW + 30 * MINUTE, NOW + 90 * MINUTE, "Le Débrief", null),
                )
        }

    private val favorites = FakeFavoritesRepository()

    private val sync = FakeCatalogSyncController()

    private fun viewModel() =
        LiveViewModel(browse, favorites, AppDispatchers(main.dispatcher, main.dispatcher), { NOW }, sync)

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `Mettre a jour updates the channels alone`() =
        runTest {
            val model = viewModel()
            model.uiState.test {
                expectMostRecentItemAfterLoading()
                model.onUpdate()
                runCurrent()
                assertThat(sync.started.single().second).isEqualTo(ContentType.LIVE)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `holding OK on a channel keeps it, holding it again takes it out`() =
        runTest {
            val model = viewModel()
            model.uiState.test {
                expectMostRecentItemAfterLoading()
                model.onToggleFavorite(1)
                assertThat(awaitItem().channels.first().favorite).isTrue()
                assertThat(favorites.marked.value).containsExactly(ContentType.LIVE to 1L)

                model.onToggleFavorite(1)
                assertThat(awaitItem().channels.first().favorite).isFalse()
            }
        }

    @Test
    fun `kept channels open TV en direct on Favoris`() =
        runTest {
            favorites.favorites.value = Favorites(channels = listOf(browse.channels.value[3]))
            viewModel().uiState.test {
                val state = awaitUntil { !it.loading && it.channels.isNotEmpty() }

                assertThat(state.categories.first().isFavorites).isTrue()
                assertThat(state.selected?.isFavorites).isTrue()
                assertThat(state.channels.map { it.name }).containsExactly("Info 24")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `Vus recemment comes under Favoris and lists the channels watched lately`() =
        runTest {
            browse.recent.value = listOf(browse.channels.value[3], browse.channels.value[0])
            val model = viewModel()
            model.uiState.test {
                val first = expectMostRecentItemAfterLoading()
                assertThat(first.categories.take(2).map { it.isFavorites to it.isRecent })
                    .containsExactly(true to false, false to true)
                    .inOrder()

                model.onSelectCategory(first.categories[1].key)
                val recent = awaitUntil { it.selected?.isRecent == true && it.channels.isNotEmpty() }
                assertThat(recent.channels.map { it.name }).containsExactly("Info 24", "Stade 1 HD").inOrder()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `provider categories as sent, the first one selected, its own channels with now and next`() =
        runTest {
            viewModel().uiState.test {
                val state = expectMostRecentItemAfterLoading()

                val providerCategories = state.categories.filterNot { it.isBuiltIn }
                assertThat(
                    providerCategories.map { it.name },
                ).containsExactly("Sport HD", "Sport FHD", "Info").inOrder()
                assertThat(state.selectedName).isEqualTo("Sport HD")
                assertThat(state.channels.map { it.name }).containsExactly("Stade 1 HD", "Arena HD").inOrder()
                val stade = state.channels.first()
                assertThat(stade.channelId).isEqualTo(1)
                assertThat(stade.quality).isEqualTo(Quality.HD)
                assertThat(stade.current?.title).isEqualTo("Demi-finale")
                assertThat(stade.next?.title).isEqualTo("Le Débrief")
                assertThat(stade.progress).isWithin(0.01f).of(0.25f)
                assertThat(state.preview).isEqualTo(stade)
                cancelAndIgnoreRemainingEvents()
            }
            assertThat(browse.guideWindows.last()).isEqualTo(HOUR_START to HOUR_START + 12 * HOUR)
        }

    @Test
    fun `focus moves the preview and another category lists its channels`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val sport = expectMostRecentItemAfterLoading()
                viewModel.onFocusChannel(sport.channels[1].key)
                assertThat(awaitItem().preview?.name).isEqualTo("Arena HD")

                viewModel.onSelectCategory(sport.categories.last().key)
                val info = awaitUntil { it.selectedName == "Info" }
                assertThat(info.channels.map { it.name }).containsExactly("Info 24")
                assertThat(info.preview?.current).isNull()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a focus move changes only the preview, the channel list is not rebuilt`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val sport = expectMostRecentItemAfterLoading()
                viewModel.onFocusChannel(sport.channels[1].key)
                assertThat(awaitItem().channels).isSameInstanceAs(sport.channels)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `hidden categories are left out`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val sport = expectMostRecentItemAfterLoading()
                browse.settings.value = CategorySettings(hidden = setOf(requireNotNull(sport.selectedCategory)))
                val state = awaitUntil { it.categories.none { category -> category.name == "Sport HD" } }
                assertThat(state.selectedName).isEqualTo("Sport FHD")
                cancelAndIgnoreRemainingEvents()
            }
        }

    private suspend fun TurbineTestContext<LiveUiState>.expectMostRecentItemAfterLoading(): LiveUiState =
        awaitUntil { !it.loading && it.channels.isNotEmpty() && it.channels.first().current != null }

    private suspend fun TurbineTestContext<LiveUiState>.awaitUntil(done: (LiveUiState) -> Boolean): LiveUiState {
        var state = awaitItem()
        while (!done(state)) state = awaitItem()
        return state
    }

    private companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE

        /** 20:50 on some day: a quarter of the 20:40–21:20 programme is over. */
        const val HOUR_START = 500_000 * HOUR
        const val NOW = HOUR_START + 50 * MINUTE
    }
}
