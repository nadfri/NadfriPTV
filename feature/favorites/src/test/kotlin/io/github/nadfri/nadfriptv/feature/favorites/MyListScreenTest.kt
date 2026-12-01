package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class MyListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val state =
        MyListUiState(
            loading = false,
            favorites = listOf(FavoriteItem(MyListTarget.Series(2), "Les Veilleurs", null, 8.1f)),
            history =
                listOf(
                    HistoryItem(MyListTarget.Movie(1), "Ligne de fuite", null, null, 0.1f, 600_000, watched = false),
                ),
        )

    private fun show(
        uiState: MyListUiState,
        actions: MyListActions = MyListActions(),
    ) {
        compose.setContent { NpTheme { MyListScreen(uiState, actions) } }
    }

    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun `the selected filter has the focus and ▶ changes it`() {
        val filters = mutableListOf<MyListFilter>()
        show(state, MyListActions(onSelectFilter = { filters += it }))
        compose.onNodeWithText("Tout").assertIsFocused()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertThat(filters).containsExactly(MyListFilter.CHANNELS)
    }

    @Test
    fun `the « Nouveaux épisodes » tab shows only while there is something new`() {
        val filters = mutableListOf<MyListFilter>()
        show(state.copy(newEpisodesCount = 3), MyListActions(onSelectFilter = { filters += it }))
        compose.onNodeWithText("Nouveaux épisodes · 3").assertIsDisplayed()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertThat(filters).containsExactly(MyListFilter.NEW_EPISODES)
    }

    @Test
    fun `a series with news shows its pill and the episode to watch`() {
        val news =
            FavoriteItem(MyListTarget.Series(2), "Les Veilleurs", null, 8.1f, NewEpisodesBadge.NewSeason(3), 3 to 1)
        show(
            MyListUiState(
                loading = false,
                filter = MyListFilter.NEW_EPISODES,
                newEpisodesCount = 1,
                favorites = listOf(news),
            ),
        )
        compose.onNodeWithText("Saison 3 disponible", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Série · S3 É1", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Historique").assertDoesNotExist()
    }

    @Test
    fun `a favourite opens its sheet`() {
        val opened = mutableListOf<MyListTarget>()
        show(state, MyListActions(onOpen = { opened += it }))
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertThat(opened).containsExactly(MyListTarget.Series(2))
    }

    @Test
    fun `the history says where the user stopped`() {
        show(state)
        compose.onNodeWithText("Film · Arrêté à 10:00").assertIsDisplayed()
    }

    @Test
    fun `an empty list says how to fill it`() {
        show(MyListUiState(loading = false))
        compose.onNodeWithText("Rien ici", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Ce que vous regardez apparaîtra ici.").assertIsDisplayed()
    }
}
