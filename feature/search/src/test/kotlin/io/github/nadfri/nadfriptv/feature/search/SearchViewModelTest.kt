package io.github.nadfri.nadfriptv.feature.search

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.SearchKey
import io.github.nadfri.nadfriptv.core.domain.search.SearchQuality
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.NO_LANGUAGE
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.model.SearchMatch
import io.github.nadfri.nadfriptv.core.model.SearchTab
import io.github.nadfri.nadfriptv.core.testing.MainDispatcherRule
import io.github.nadfri.nadfriptv.core.testing.repository.FakeBrowseRepository
import io.github.nadfri.nadfriptv.core.testing.repository.FakeSearchRepository
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import io.github.nadfri.nadfriptv.core.testing.testDispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val browse = FakeBrowseRepository().apply { signIn() }
    private val search =
        FakeSearchRepository().apply {
            categories.value =
                listOf(
                    TestTitles.category(ContentType.MOVIE, "1", "FR ✪ Films"),
                    TestTitles.category(ContentType.MOVIE, "2", "AR ❖ أفلام FHD"),
                    TestTitles.category(ContentType.SERIES, "3", "FR ✪ Séries"),
                    TestTitles.category(ContentType.LIVE, "4", "VIP ❖ Chaînes"),
                )
            matches.value =
                listOf(
                    match(SearchKind.MOVIE, 1, "FR ✪ Le Retour d'Avatar - 2015", "1", rating = 9f),
                    match(SearchKind.MOVIE, 2, "FR ✪ Avatar - 2009 [4K]", "1", rating = 7f),
                    match(SearchKind.MOVIE, 3, "AR ❖ Avatar", "2", rating = 8f),
                    match(SearchKind.SERIES, 4, "FR ✪ Avatar, le dernier maître de l'air", "3"),
                    match(SearchKind.CHANNEL, 5, "Avatar TV HEVC", "4"),
                )
        }

    private fun match(kind: SearchKind, id: Long, name: String, category: String, rating: Float? = null) =
        SearchMatch(kind, id, name, null, rating, null, category)

    private fun TestScope.viewModel(tab: SearchTab = SearchTab.ALL): SearchViewModel {
        val model = SearchViewModel(tab, "fr", browse, search, testDispatchers(testScheduler))
        backgroundScope.launch { model.uiState.collect {} }
        return model
    }

    private fun TestScope.typed(text: String, tab: SearchTab = SearchTab.ALL): SearchViewModel {
        val model = viewModel(tab)
        model.onQueryChange(text)
        advanceUntilIdle()
        return model
    }

    private fun SearchViewModel.ids() = uiState.value.results.map { it.id }

    @Test
    fun `the names are searched once the typing pauses, not at every key`() =
        runTest(main.dispatcher) {
            val model = viewModel()
            listOf("a", "av", "ava").forEach {
                model.onQueryChange(it)
                advanceTimeBy(100)
            }
            assertThat(search.searched).isEmpty()

            advanceUntilIdle()

            assertThat(search.searched).containsExactly("ava")
            assertThat(model.uiState.value.searching).isFalse()
        }

    @Test
    fun `the results mix the kinds, the best matches first, and each tab tells its count`() =
        runTest(main.dispatcher) {
            val model = typed("avatar")

            // In French and without language: the Arabic film waits behind the filter.
            assertThat(model.ids()).containsExactly(2L, 4L, 5L, 1L).inOrder()
            assertThat(model.uiState.value.tabCounts)
                .containsExactly(SearchTab.ALL, 4, SearchTab.CHANNELS, 1, SearchTab.MOVIES, 2, SearchTab.SERIES, 1)
        }

    @Test
    fun `a favourite comes first among titles that match as well`() =
        runTest(main.dispatcher) {
            search.boosted.value = setOf(SearchKey(SearchKind.SERIES, 4))

            assertThat(typed("avatar").ids().first()).isEqualTo(4L)
        }

    @Test
    fun `opened from a section, the search starts on its tab`() =
        runTest(main.dispatcher) {
            val model = typed("avatar", SearchTab.SERIES)

            assertThat(model.ids()).containsExactly(4L)
            model.onSelectTab(SearchTab.MOVIES)
            advanceUntilIdle()
            assertThat(model.ids()).containsExactly(2L, 1L).inOrder()
        }

    @Test
    fun `the interface language and « Sans langue » are kept until the user picks others`() =
        runTest(main.dispatcher) {
            val state = typed("avatar", SearchTab.MOVIES).uiState.value

            assertThat(state.chosenLanguages).containsExactly("fr", NO_LANGUAGE)
            assertThat(state.languages)
                .containsExactly(
                    LanguageOption("fr", 2, checked = true),
                    LanguageOption("ar", 1, checked = false),
                    LanguageOption(NO_LANGUAGE, 0, checked = true),
                ).inOrder()
        }

    @Test
    fun `a language unchecked keeps its row while the panel is open, even without results`() =
        runTest(main.dispatcher) {
            // Bug seen on the TV: unchecking « Sans langue » (0) removed the focused row, the focus fell behind.
            val model = typed("avatar", SearchTab.MOVIES)
            model.onOpenPanel(SearchPanel.LANGUAGES)
            advanceUntilIdle()

            model.onToggleLanguage(NO_LANGUAGE)
            advanceUntilIdle()

            assertThat(model.uiState.value.languages)
                .containsExactly(
                    LanguageOption("fr", 2, checked = true),
                    LanguageOption("ar", 1, checked = false),
                    LanguageOption(NO_LANGUAGE, 0, checked = false),
                ).inOrder()
            model.onClosePanel()
            advanceUntilIdle()
            assertThat(
                model.uiState.value.languages
                    .map { it.code },
            ).containsExactly("fr", "ar")
        }

    @Test
    fun `with nothing in the languages kept, the others are counted and shown on demand, the choice unchanged`() =
        runTest(main.dispatcher) {
            search.matches.value = listOf(match(SearchKind.MOVIE, 3, "AR ❖ Avatar", "2"))
            val model = typed("avatar")
            assertThat(model.uiState.value.results).isEmpty()
            assertThat(model.uiState.value.otherLanguages).isEqualTo(1)

            model.onShowOtherLanguages()
            advanceUntilIdle()

            assertThat(model.ids()).containsExactly(3L)
            assertThat(model.uiState.value.chosenLanguages).containsExactly("fr", NO_LANGUAGE)
            assertThat(search.savedLanguages).isEqualTo(FakeSearchRepository.NOT_SAVED)
        }

    @Test
    fun `a language checked is shown and saved for the next searches`() =
        runTest(main.dispatcher) {
            val model = typed("avatar", SearchTab.MOVIES)

            model.onToggleLanguage("ar")
            advanceUntilIdle()

            assertThat(model.ids()).containsExactly(3L, 2L, 1L).inOrder()
            assertThat(search.savedLanguages).containsExactly("fr", "ar", NO_LANGUAGE)
        }

    @Test
    fun `the quality filter keeps the titles with a quality checked, HEVC apart`() =
        runTest(main.dispatcher) {
            val model = typed("avatar")
            model.onToggleLanguage("ar")
            advanceUntilIdle()
            assertThat(
                model.uiState.value.qualities
                    .map { it.quality to it.count },
            ).containsExactly(SearchQuality.UHD to 1, SearchQuality.FHD to 1, SearchQuality.HEVC to 1)
                .inOrder()

            model.onToggleQuality(SearchQuality.HEVC)
            advanceUntilIdle()
            assertThat(model.ids()).containsExactly(5L)

            model.onChooseQualities(SearchQuality.FHD_AND_UP)
            advanceUntilIdle()
            assertThat(model.ids()).containsExactly(3L, 2L).inOrder()

            model.onChooseQualities(emptySet())
            advanceUntilIdle()
            assertThat(model.uiState.value.chosenQualities).isEmpty()
            assertThat(model.ids()).hasSize(5)
        }

    @Test
    fun `emptying the field clears the results at once`() =
        runTest(main.dispatcher) {
            val model = typed("avatar")

            model.onQueryChange("")
            advanceTimeBy(1)

            assertThat(model.uiState.value.results).isEmpty()
            assertThat(model.uiState.value.nothingFound).isFalse()
        }

    @Test
    fun `a text nothing matches says so`() =
        runTest(main.dispatcher) {
            assertThat(typed("zzz").uiState.value.nothingFound).isTrue()
        }

    @Test
    fun `a panel opens over the results and closes`() =
        runTest(main.dispatcher) {
            val model = viewModel()
            model.onOpenPanel(SearchPanel.QUALITIES)
            advanceUntilIdle()
            assertThat(model.uiState.value.panel).isEqualTo(SearchPanel.QUALITIES)

            model.onClosePanel()
            advanceUntilIdle()
            assertThat(model.uiState.value.panel).isNull()
        }
}
