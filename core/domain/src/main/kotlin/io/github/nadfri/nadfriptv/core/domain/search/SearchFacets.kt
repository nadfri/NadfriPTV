package io.github.nadfri.nadfriptv.core.domain.search

import io.github.nadfri.nadfriptv.core.model.NO_LANGUAGE
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.model.SearchTab

/** What the user narrowed the results to. */
data class SearchFilters(
    val tab: SearchTab = SearchTab.ALL,
    /** Languages kept (see [CategoryLanguage]), [NO_LANGUAGE] for « Sans langue ». */
    val languages: Set<String> = emptySet(),
    /** « Les montrer »: the results in other languages, for this search only, without changing [languages]. */
    val allLanguages: Boolean = false,
    /** Qualities kept; empty keeps them all (« Toutes les qualités »). */
    val qualities: Set<SearchQuality> = emptySet(),
)

/**
 * The results shown and what each filter would show: each count applies every other filter, never its
 * own, so a box always says how many titles checking it adds.
 */
data class SearchFacets(
    val shown: List<SearchHit>,
    /** Results of each tab, after the language and quality filters. */
    val tabCounts: Map<SearchTab, Int>,
    /** Languages present in the results of the tab, with their count, most frequent first. */
    val languages: List<Pair<String, Int>>,
    /** Qualities present in the results of the tab and languages, in the order of the panel. */
    val qualities: List<Pair<SearchQuality, Int>>,
    /** Results of the tab left out only by the language filter: « 12 dans d'autres langues ». */
    val otherLanguages: Int,
) {
    companion object {
        /** [hits] in their order (see [SearchRanking.order]). */
        fun of(hits: List<SearchHit>, filters: SearchFilters): SearchFacets {
            val inLanguage = { hit: SearchHit -> filters.allLanguages || hit.languageKey in filters.languages }
            val inQuality = { hit: SearchHit ->
                filters.qualities.isEmpty() ||
                    hit.qualities.any(filters.qualities::contains)
            }
            val inTab = { hit: SearchHit -> filters.tab.has(hit.match.kind) }
            val filtered = hits.filter { inLanguage(it) && inQuality(it) }
            val tabbed = hits.filter(inTab)
            return SearchFacets(
                shown = filtered.filter(inTab),
                tabCounts = SearchTab.entries.associateWith { tab -> filtered.count { tab.has(it.match.kind) } },
                languages =
                    tabbed
                        .filter(inQuality)
                        .groupingBy { it.languageKey }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .map { it.key to it.value },
                qualities =
                    tabbed.filter(inLanguage).let { kept ->
                        SearchQuality.entries.mapNotNull { quality ->
                            kept.count { quality in it.qualities }.takeIf { it > 0 }?.let { quality to it }
                        }
                    },
                otherLanguages = tabbed.count { inQuality(it) && !inLanguage(it) },
            )
        }
    }
}

/** The language of a hit as the filter names it: [NO_LANGUAGE] for « Sans langue ». */
val SearchHit.languageKey: String get() = language ?: NO_LANGUAGE

fun SearchTab.has(kind: SearchKind): Boolean =
    when (this) {
        SearchTab.ALL -> true
        SearchTab.CHANNELS -> kind == SearchKind.CHANNEL
        SearchTab.MOVIES -> kind == SearchKind.MOVIE
        SearchTab.SERIES -> kind == SearchKind.SERIES
    }
