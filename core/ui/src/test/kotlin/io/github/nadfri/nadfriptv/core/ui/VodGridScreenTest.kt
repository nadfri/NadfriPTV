package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.compose.collectAsLazyPagingItems
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.component.NP_FAVORITE_TAG
import io.github.nadfri.nadfriptv.core.designsystem.component.NP_PROGRESS_TAG
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.browse.MergedCategory
import io.github.nadfri.nadfriptv.core.domain.browse.VodSelection
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.model.VodSort
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VodGridScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val state =
        VodGridUiState(
            categories = listOf(GridCategory("action", "Action"), GridCategory("thriller", "Thriller")),
            selectedCategory = "action",
            selectedName = "Action",
            count = 7,
            loading = false,
        )

    private val read = LoadState.NotLoading(endOfPaginationReached = true).let { LoadStates(it, it, it) }

    private fun posters(count: Int) = (1L..count).map { PosterItem(it, "Film $it", null, 7.5f, 2024) }

    private fun show(
        posters: List<PosterItem>,
        actions: VodGridActions = VodGridActions(),
        uiState: VodGridUiState = state,
    ) {
        compose.setContent {
            val items = flowOf(PagingData.from(posters, sourceLoadStates = read)).collectAsLazyPagingItems()
            NpTheme {
                VodGridScreen(uiState, items, VodGridTexts("Films", "Action · 7 films", "Aucun film ici."), actions)
            }
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun `the first poster has the focus, with its rating and year`() {
        show(posters(7))

        compose.onNodeWithText("Film 1").assertExists()
        compose.onNodeWithText("Action · 7 films").assertExists()
        compose.onAllNodesWithText("7,5").assertCountEquals(7)
        compose.onAllNodesWithText("2024").assertCountEquals(7)
        compose.waitForIdle()
        compose.onNodeWithText("Film 1").assertIsFocused()
    }

    @Test
    fun `a poster wears its quality, a language other than French, its seasons and « Nouveau »`() {
        val own = "FR"
        val loaded = PosterItem(1, "Station Kepler", null, 8.1f, 2022, listOf("4K"), language = "IT")
        val ownLanguage = PosterItem(2, "Le Phare", null, null, 2018, language = own)
        show(
            listOf(loaded, ownLanguage),
            uiState = state.copy(seasonCounts = mapOf(1L to 3), badges = TitleBadges(newIds = setOf(1L))),
        )

        listOf("4K", "IT", "3 saisons", "Nouveau").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNodeWithText(own).assertDoesNotExist()
    }

    @Test
    fun `a followed series shows the existing season badge instead of Nouveau`() {
        val updated = PosterItem(1, "Le Phare", null, null, null)
        val badges = TitleBadges(setOf(1L), setOf(1L), mapOf(1L to NewEpisodesBadge.NewSeason(3)))
        show(listOf(updated), uiState = state.copy(badges = badges))

        compose.onNodeWithText("Saison 3 disponible").assertIsDisplayed()
        compose.onNodeWithText("Nouveau").assertDoesNotExist()
    }

    @Test
    fun `without a rating, a quality keeps its place under « -- »`() {
        val unrated = PosterItem(1, "Le Phare", null, null, 2018, listOf("HD"))
        val bare = PosterItem(2, "Nuit rouge", null, null, 2021)
        show(listOf(unrated, bare))

        compose.onAllNodesWithText("--").assertCountEquals(1)
        compose.onNodeWithText("HD").assertExists()
    }

    @Test
    fun `a started film shows its progress under the poster`() {
        show(posters(2), uiState = state.copy(progress = mapOf(1L to 0.25f)))

        compose.onAllNodesWithTag(NP_PROGRESS_TAG, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun `only the kept titles wear a heart`() {
        show(posters(3), uiState = state.copy(favoriteIds = setOf(2L, 3L)))

        compose.onAllNodesWithTag(NP_FAVORITE_TAG, useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `down moves to the next row of five posters and ok opens it`() {
        val opened = mutableListOf<Long>()
        show(posters(7), VodGridActions(onOpen = { opened += it }))
        compose.waitForIdle()

        press(Key.DirectionDown)
        press(Key.DirectionCenter)

        assertThat(opened).containsExactly(6L)
    }

    @Test
    fun `posters that arrive after the screen still get the focus`() {
        val pages = MutableStateFlow(PagingData.empty<PosterItem>())
        compose.setContent {
            val items = pages.collectAsLazyPagingItems()
            NpTheme {
                VodGridScreen(
                    state,
                    items,
                    VodGridTexts("Films", "Action · 7 films", "Aucun film ici."),
                    VodGridActions(),
                )
            }
        }
        compose.waitForIdle()

        pages.value = PagingData.from(posters(7))
        compose.waitForIdle()

        compose.onNodeWithText("Film 1").assertIsFocused()
    }

    @Test
    fun `a new category keeps the focus where the user put it`() {
        val pages = MutableStateFlow(PagingData.from(posters(7)))
        compose.setContent {
            val items = pages.collectAsLazyPagingItems()
            NpTheme {
                VodGridScreen(
                    state,
                    items,
                    VodGridTexts("Films", "Action · 7 films", "Aucun film ici."),
                    VodGridActions(),
                )
            }
        }
        compose.waitForIdle()
        press(Key.DirectionLeft)

        pages.value = PagingData.from(posters(3).map { it.copy(id = it.id + 100, title = "Autre ${it.id}") })
        compose.waitForIdle()

        compose.onNode(isFocused()).assert(hasText("Action") or hasText("Thriller"))
    }

    @Test
    fun `the D pad can leave a newest poster and select Favoris without sort tabs`() {
        val newest = VodSelection.Newest
        val favorites = MergedCategory.Favorites
        val chosen = mutableListOf<String>()
        show(
            posters(2),
            actions = VodGridActions(onSelectCategory = { chosen += it }),
            uiState =
                state.copy(
                    categories = listOf(GridCategory(newest.key, ""), GridCategory(favorites.key, "")),
                    selectedCategory = newest.key,
                ),
        )
        compose.onNodeWithText("Film 1").assertIsFocused()
        compose.onNodeWithText("Plus récents").assertDoesNotExist()

        press(Key.DirectionLeft)
        press(Key.DirectionUp)
        compose.onNodeWithText("NOUVEAUTÉS").assertIsFocused()
        press(Key.DirectionDown)
        compose.onNodeWithText("FAVORIS").assertIsFocused()
        press(Key.DirectionCenter)

        assertThat(chosen).containsExactly(favorites.key)
    }

    @Test
    fun `another category starts at the top of the grid`() {
        val ui = MutableStateFlow(state.copy(count = 40))
        val pages = MutableStateFlow(PagingData.from(posters(40), sourceLoadStates = read))
        compose.setContent {
            val items = pages.collectAsLazyPagingItems()
            val uiState by ui.collectAsState()
            NpTheme {
                VodGridScreen(
                    uiState,
                    items,
                    VodGridTexts("Films", "Action", "Aucun film ici."),
                    VodGridActions(),
                )
            }
        }
        compose.waitForIdle()
        repeat(6) { press(Key.DirectionDown) }
        compose.onNodeWithText("Film 1").assertIsNotDisplayed()

        press(Key.DirectionLeft)
        ui.value = ui.value.copy(selectedCategory = "thriller", selectedName = "Thriller")
        pages.value =
            PagingData.from(
                posters(40).map { it.copy(id = it.id + 100, title = "Autre ${it.id}") },
                sourceLoadStates = read,
            )
        compose.waitForIdle()

        compose.onNodeWithText("Autre 1").assertIsDisplayed()
    }

    @Test
    fun `left from the first column reaches the categories`() {
        val selected = mutableListOf<String>()
        show(posters(3), VodGridActions(onSelectCategory = { selected += it }))
        compose.waitForIdle()

        press(Key.DirectionLeft)
        press(Key.DirectionCenter)

        assertThat(selected).hasSize(1)
    }

    @Test
    fun `up from the posters reaches the sort and ok changes it`() {
        val sorts = mutableListOf<VodSort>()
        show(posters(5), VodGridActions(onSelectSort = { sorts += it }))
        compose.waitForIdle()

        press(Key.DirectionUp)
        press(Key.DirectionCenter)

        assertThat(sorts).hasSize(1)
        compose.onNodeWithText("Mieux notés").assertExists()
    }

    /** One page of [items], given only once [gate] opens: a category being read from the base. */
    private class GatedSource(
        private val items: List<PosterItem>,
        private val gate: CompletableDeferred<Unit>,
    ) : PagingSource<Int, PosterItem>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PosterItem> {
            gate.await()
            return LoadResult.Page(items, prevKey = null, nextKey = null)
        }

        override fun getRefreshKey(state: PagingState<Int, PosterItem>): Int? = null
    }

    private fun pager(items: List<PosterItem>, gate: CompletableDeferred<Unit>) =
        Pager(PagingConfig(pageSize = 20)) { GatedSource(items, gate) }.flow

    /** Shows the posters of one category, then switches to [next], which loads until its gate opens. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun switchCategory(next: CompletableDeferred<Unit>) {
        val category = MutableStateFlow(pager(posters(7), CompletableDeferred(Unit)))
        compose.setContent {
            val items = remember { category.flatMapLatest { it } }.collectAsLazyPagingItems()
            NpTheme {
                VodGridScreen(
                    state,
                    items,
                    VodGridTexts("Films", "Action · 7 films", "Aucun film ici."),
                    VodGridActions(),
                )
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        category.value = pager(posters(3).map { it.copy(id = it.id + 100, title = "Autre ${it.id}") }, next)
        compose.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `the old posters stay veiled, with the dots, while the new category loads`() {
        switchCategory(CompletableDeferred())

        compose.mainClock.autoAdvance = true
        compose.waitUntil { compose.onAllNodesWithTag(POSTER_DOTS_TAG).fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("Film 1").assertExists()
        compose.onNodeWithTag(POSTER_VEIL_TAG).assertExists()
        compose.onNodeWithTag(POSTER_DOTS_TAG).assertExists()
    }

    @Test
    fun `the veil goes with the old posters`() {
        val next = CompletableDeferred<Unit>()
        switchCategory(next)
        compose.mainClock.advanceTimeBy(DOTS_DELAY_MS + 100)

        next.complete(Unit)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        compose.onNodeWithText("Autre 1").assertExists()
        compose.onNodeWithText("Film 1").assertDoesNotExist()
        compose.onNodeWithTag(POSTER_VEIL_TAG).assertDoesNotExist()
    }

    @Test
    fun `a category read at once never shows the veil`() {
        switchCategory(CompletableDeferred(Unit))
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        compose.onNodeWithText("Autre 1").assertExists()
        compose.onNodeWithTag(POSTER_VEIL_TAG).assertDoesNotExist()
    }

    @Test
    fun `nothing says the category is empty while its titles load`() {
        compose.setContent {
            val items = emptyFlow<PagingData<PosterItem>>().collectAsLazyPagingItems()
            NpTheme { VodGridScreen(state, items, VodGridTexts("Films", null, "Aucun film ici."), VodGridActions()) }
        }

        compose.onNodeWithText("Aucun film ici.").assertDoesNotExist()
    }

    @Test
    fun `an empty category says so`() {
        show(emptyList())

        compose.onNodeWithText("Aucun film ici.").assertExists()
    }
}
