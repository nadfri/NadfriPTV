package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.component.NP_FAVORITE_TAG
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.model.VodSort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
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
