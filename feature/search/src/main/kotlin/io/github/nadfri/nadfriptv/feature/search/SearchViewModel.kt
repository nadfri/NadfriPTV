package io.github.nadfri.nadfriptv.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.normalizedForMatching
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.SearchKey
import io.github.nadfri.nadfriptv.core.data.repository.SearchRepository
import io.github.nadfri.nadfriptv.core.domain.search.CategoryFacts
import io.github.nadfri.nadfriptv.core.domain.search.SearchFacets
import io.github.nadfri.nadfriptv.core.domain.search.SearchFilters
import io.github.nadfri.nadfriptv.core.domain.search.SearchHit
import io.github.nadfri.nadfriptv.core.domain.search.SearchQuality
import io.github.nadfri.nadfriptv.core.domain.search.SearchRanking
import io.github.nadfri.nadfriptv.core.domain.search.TitleFacts
import io.github.nadfri.nadfriptv.core.model.NO_LANGUAGE
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.model.SearchMatch
import io.github.nadfri.nadfriptv.core.model.SearchTab
import io.github.nadfri.nadfriptv.core.model.UserPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Recherche (SPEC-UX screen 13). Each letter searches the names again after [DEBOUNCE_MS]; the results
 * are then ordered, split by tab and filtered by language and quality, all off the main thread.
 * The quality filter lives as long as the page; the languages kept are saved for the next searches.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel(assistedFactory = SearchViewModel.Factory::class)
class SearchViewModel
    @AssistedInject
    constructor(
        @Assisted initialTab: SearchTab,
        /** The language the app speaks (« fr »): kept by default, with « Sans langue ». */
        @Assisted private val interfaceLanguage: String,
        browse: BrowseRepository,
        private val search: SearchRepository,
        dispatchers: AppDispatchers,
    ) : ViewModel() {
        private val query = MutableStateFlow("")
        private val choices = MutableStateFlow(Choices(tab = initialTab))

        /** What each title's own name tells, read once: the next letters find the same titles again. */
        private val titleFacts = ConcurrentHashMap<SearchKey, TitleFacts>()

        private val preferences: Flow<UserPreferences?> =
            browse.session.map { it?.preferences }.distinctUntilChanged()

        private val playlistId: Flow<Long?> = browse.session.map { it?.playlist?.id }.distinctUntilChanged()

        /** The categories' facts and the titles to put first, for the playlist being watched. */
        private val context: Flow<SearchContext> =
            playlistId
                .flatMapLatest { id ->
                    if (id == null) return@flatMapLatest flowOf(SearchContext())
                    combine(
                        search.categories(id).map { list ->
                            list.associate {
                                (SearchKind.of(it.type) to it.remoteId) to
                                    CategoryFacts.of(it.name)
                            }
                        },
                        search.boosted(id),
                        ::SearchContext,
                    )
                }.flowOn(dispatchers.default)

        /** What was typed, searched once the typing pauses; an empty field clears the results at once. */
        private val found: Flow<Found> =
            playlistId.flatMapLatest { id ->
                query
                    .debounce { if (it.isBlank()) 0L else DEBOUNCE_MS }
                    .distinctUntilChanged()
                    .mapLatest { text ->
                        val matches = if (id == null || text.isBlank()) emptyList() else search.search(id, text, LIMIT)
                        Found(text, matches)
                    }
            }

        private val hits: Flow<Ranked> =
            combine(found, context) { found, context -> rank(found, context) }.flowOn(dispatchers.default)

        val uiState: StateFlow<SearchUiState> =
            combine(query, hits, choices, preferences) { typed, ranked, choices, preferences ->
                val languages = choices.languages ?: preferences.defaultLanguages()
                val filters = SearchFilters(choices.tab, languages, choices.allLanguages, choices.qualities)
                val facets = SearchFacets.of(ranked.hits, filters)
                SearchUiState(
                    query = typed,
                    searching = typed.isNotBlank() && typed != ranked.text,
                    tab = choices.tab,
                    tabCounts = facets.tabCounts,
                    results = facets.shown.map { it.toItem() },
                    languages = facets.optionsOf(languages, choices.listedLanguages),
                    chosenLanguages = languages,
                    allLanguages = choices.allLanguages,
                    otherLanguages = facets.otherLanguages.takeUnless { choices.allLanguages } ?: 0,
                    qualities = facets.qualityOptionsOf(choices.qualities),
                    chosenQualities = choices.qualities,
                    panel = choices.panel,
                    total = ranked.hits.size,
                )
            }.flowOn(dispatchers.default)
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    SearchUiState(tab = initialTab),
                )

        fun onQueryChange(text: String) {
            query.value = text
        }

        fun onSelectTab(tab: SearchTab) = choices.update { it.copy(tab = tab) }

        /** The languages listed stay while their panel is open: a row never vanishes under the focus. */
        fun onOpenPanel(panel: SearchPanel) {
            val listed = uiState.value.languages.mapTo(mutableSetOf()) { it.code }
            choices.update { it.copy(panel = panel, listedLanguages = listed) }
        }

        fun onClosePanel() = choices.update { it.copy(panel = null, listedLanguages = emptySet()) }

        /** Checks or unchecks a language; the choice is kept for the next searches. */
        fun onToggleLanguage(code: String) {
            val current = uiState.value.chosenLanguages
            val next = if (code in current) current - code else current + code
            choices.update { it.copy(languages = next, allLanguages = false) }
            viewModelScope.launch { search.saveLanguages(next) }
        }

        /** « Les montrer »: the results in other languages, this time only. */
        fun onShowOtherLanguages() = choices.update { it.copy(allLanguages = true) }

        fun onToggleQuality(quality: SearchQuality) =
            choices.update {
                it.copy(
                    qualities =
                        if (quality in
                            it.qualities
                        ) {
                            it.qualities - quality
                        } else {
                            it.qualities + quality
                        },
                )
            }

        /** A shortcut of the panel: « Toutes les qualités » (empty) or « FHD et plus ». */
        fun onChooseQualities(qualities: Set<SearchQuality>) = choices.update { it.copy(qualities = qualities) }

        private fun rank(found: Found, context: SearchContext): Ranked {
            val typed = found.text.normalizedForMatching()
            val hits =
                found.matches.map { match ->
                    val key = SearchKey(match.kind, match.id)
                    val title = titleFacts.getOrPut(key) { TitleFacts.of(match.name, match.year) }
                    val category =
                        match.categoryRemoteId?.let { context.categories[match.kind to it] } ?: CategoryFacts.None
                    SearchHit.of(match, title, category, typed, key in context.boosted)
                }
            return Ranked(found.text, hits.sortedWith(SearchRanking.order))
        }

        /** The interface language and « Sans langue », until the user picks others. */
        private fun UserPreferences?.defaultLanguages(): Set<String> =
            this?.searchLanguages ?: setOf(interfaceLanguage, NO_LANGUAGE)

        /** What the user chose on this page. [languages] null follows the saved choice. */
        private data class Choices(
            val tab: SearchTab,
            val qualities: Set<SearchQuality> = emptySet(),
            val languages: Set<String>? = null,
            val allLanguages: Boolean = false,
            val panel: SearchPanel? = null,
            /** Languages listed when the panel opened, kept there even unchecked and without results. */
            val listedLanguages: Set<String> = emptySet(),
        )

        private data class SearchContext(
            val categories: Map<Pair<SearchKind, String>, CategoryFacts> = emptyMap(),
            val boosted: Set<SearchKey> = emptySet(),
        )

        private data class Found(val text: String, val matches: List<SearchMatch>)

        private class Ranked(val text: String, val hits: List<SearchHit>)

        @AssistedFactory
        interface Factory {
            fun create(initialTab: SearchTab, interfaceLanguage: String): SearchViewModel
        }

        companion object {
            /** The pause in the typing after which the names are searched. */
            const val DEBOUNCE_MS = 250L

            /** Results kept of each kind, the best matches first: enough for any grid, quick on an old box. */
            const val LIMIT = 2_000

            private const val STOP_TIMEOUT_MS = 5_000L
        }
    }
