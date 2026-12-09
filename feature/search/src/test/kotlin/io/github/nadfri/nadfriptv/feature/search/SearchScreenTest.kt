package io.github.nadfri.nadfriptv.feature.search

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.domain.search.SearchQuality
import io.github.nadfri.nadfriptv.core.model.NO_LANGUAGE
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.model.SearchTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-w960dp-h540dp")
class SearchScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val results =
        SearchUiState(
            query = "avatar",
            tabCounts =
                mapOf(
                    SearchTab.ALL to 2,
                    SearchTab.CHANNELS to 1,
                    SearchTab.MOVIES to 1,
                    SearchTab.SERIES to 0,
                ),
            results =
                listOf(
                    SearchItem(SearchKind.MOVIE, 1, "Avatar", null, 7.4f, 2009, listOf("4K")),
                    SearchItem(SearchKind.CHANNEL, 2, "Avatar TV HEVC", null, null, null, listOf("HEVC")),
                ),
            languages = listOf(LanguageOption("fr", 1, checked = true), LanguageOption("ar", 3, checked = false)),
            chosenLanguages = setOf("fr", NO_LANGUAGE),
            total = 5,
        )

    private fun show(state: SearchUiState, actions: SearchActions = SearchActions()) {
        compose.setContent { NpTheme { SearchScreen(state, actions) } }
    }

    private fun press(key: Key) = compose.onRoot().performKeyInput { pressKey(key) }

    @Test
    fun `the tabs tell their counts and the results wear their kind`() {
        show(results)

        compose.onNodeWithText("Tout · 2").assertIsDisplayed()
        compose.onNodeWithText("Chaînes · 1").assertIsDisplayed()
        compose.onNodeWithText("FILM").assertIsDisplayed()
        compose.onNodeWithText("CHAÎNE").assertIsDisplayed()
        compose.onNodeWithText("Langues : Français").assertIsDisplayed()
        compose.onNodeWithText("Qualité : Toutes").assertIsDisplayed()
    }

    @Test
    fun `choosing a result opens it`() {
        val opened = mutableListOf<SearchItem>()
        show(results, SearchActions(onOpen = { opened += it }))

        compose.onNodeWithText("Avatar").performSemanticsAction(SemanticsActions.OnClick)

        assertThat(opened.map { it.id }).containsExactly(1L)
    }

    @Test
    fun `the field has the focus, and Back empties it before leaving`() {
        val typed = mutableListOf<String>()
        show(results, SearchActions(onQueryChange = { typed += it }))
        compose.waitForIdle()

        compose.onNodeWithText("avatar").assertIsFocused()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        assertThat(typed).contains("")
    }

    @Test
    fun `the language panel lists the languages with their counts, OK checks one`() {
        val toggled = mutableListOf<String>()
        show(results.copy(panel = SearchPanel.LANGUAGES), SearchActions(onToggleLanguage = { toggled += it }))
        compose.waitForIdle()

        compose.onNodeWithText("Français").assertIsOn()
        compose.onNodeWithText("Arabe").assertIsOff()
        compose.onNodeWithText("Français").assertIsFocused()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)

        assertThat(toggled).containsExactly("ar")
    }

    @Test
    fun `an active quality filter shows on its button, and Back closes the panel`() {
        var closed = false
        val state =
            results.copy(
                chosenQualities = setOf(SearchQuality.UHD, SearchQuality.FHD),
                panel = SearchPanel.QUALITIES,
            )
        show(state, SearchActions(onClosePanel = { closed = true }))

        compose.onNodeWithText("Qualité : 4K, FHD").assertIsDisplayed()
        compose.onNodeWithText("FHD et plus").assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        assertThat(closed).isTrue()
    }

    @Test
    fun `a closed panel gives the focus back to its button, not to the field`() {
        var state by mutableStateOf(results)
        compose.setContent {
            NpTheme {
                SearchScreen(
                    state,
                    SearchActions(
                        onOpenPanel = { state = state.copy(panel = it) },
                        onClosePanel = { state = state.copy(panel = null) },
                    ),
                )
            }
        }
        compose.onNodeWithText("Langues : Français").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onNodeWithText("Langues : Français").assertIsFocused()
    }

    @Test
    fun `with nothing in the languages kept, the others are offered`() {
        var shown = false
        val state =
            results.copy(
                results = emptyList(),
                tabCounts = SearchTab.entries.associateWith { 0 },
                otherLanguages = 3,
            )
        show(state, SearchActions(onShowOtherLanguages = { shown = true }))

        compose.onNodeWithText("Aucun résultat en français · 3 dans d'autres langues").assertIsDisplayed()
        compose.onNodeWithText("Les montrer").performSemanticsAction(SemanticsActions.OnClick)

        assertThat(shown).isTrue()
    }

    @Test
    fun `nothing found says so`() {
        show(SearchUiState(query = "zzz"))

        compose.onNodeWithText("Aucun résultat pour « zzz ».").assertIsDisplayed()
    }
}
