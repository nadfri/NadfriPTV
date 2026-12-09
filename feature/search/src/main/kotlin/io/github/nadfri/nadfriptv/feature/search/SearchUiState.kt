package io.github.nadfri.nadfriptv.feature.search

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.search.SearchFacets
import io.github.nadfri.nadfriptv.core.domain.search.SearchHit
import io.github.nadfri.nadfriptv.core.domain.search.SearchQuality
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.model.SearchTab

/** The panel open over the results, if any. */
enum class SearchPanel { LANGUAGES, QUALITIES }

/** One card of the result grid: a poster for a film or series, a logo tile for a channel. */
@Immutable
data class SearchItem(
    val kind: SearchKind,
    val id: Long,
    val title: String,
    val imageUrl: String?,
    val rating: Float?,
    val year: Int?,
    /** « 4K », « HEVC »…: what the name or the category announces. */
    val qualities: List<String>,
) {
    /** Stable across searches: a card keeps its place when the next letter keeps its title. */
    val key: String get() = "${kind.name}-$id"
}

/** A box of the language panel: [code] as `CategoryLanguage` gives it, `NO_LANGUAGE` for « Sans langue ». */
@Immutable
data class LanguageOption(val code: String, val count: Int, val checked: Boolean)

@Immutable
data class QualityOption(val quality: SearchQuality, val count: Int, val checked: Boolean)

/** Recherche (SPEC-UX screen 13): the field, the tabs with their counts, the filters and the results. */
@Immutable
data class SearchUiState(
    val query: String = "",
    /** A search is under way for what was typed last: the results shown are those of the text before. */
    val searching: Boolean = false,
    val tab: SearchTab = SearchTab.ALL,
    /** Results of each tab, after the filters. */
    val tabCounts: Map<SearchTab, Int> = SearchTab.entries.associateWith { 0 },
    val results: List<SearchItem> = emptyList(),
    /** Languages present in the results of the tab, most frequent first, then the others kept. */
    val languages: List<LanguageOption> = emptyList(),
    /** The languages kept, for the button: present in the results or not. */
    val chosenLanguages: Set<String> = emptySet(),
    /** « Les montrer » was chosen: every language is shown, the choice is kept for later. */
    val allLanguages: Boolean = false,
    /** Results of the tab left out by the language filter alone: « 12 dans d'autres langues ». */
    val otherLanguages: Int = 0,
    val qualities: List<QualityOption> = emptyList(),
    /** Empty: every quality (« Toutes »). */
    val chosenQualities: Set<SearchQuality> = emptySet(),
    val panel: SearchPanel? = null,
    /** Every match of the text, before the tabs and the filters. */
    val total: Int = 0,
) {
    /** Nothing at all matches the text, in any tab, language or quality. */
    val nothingFound: Boolean get() = query.isNotBlank() && !searching && total == 0
}

internal fun SearchHit.toItem(): SearchItem {
    val channel = match.kind == SearchKind.CHANNEL
    return SearchItem(
        kind = match.kind,
        id = match.id,
        // A channel keeps its whole name: « TF1 HD » and « TF1 HEVC » must be told apart.
        title = if (channel) match.name.trim() else title,
        imageUrl = match.imageUrl,
        rating = match.rating,
        year = year.takeUnless { channel },
        qualities = qualities.sortedBy { it.ordinal }.map { it.label },
    )
}

/**
 * The languages of the results, then those kept or [listed] that the results lack (so they can still be
 * unchecked, and a row just unchecked stays in its place).
 */
internal fun SearchFacets.optionsOf(
    chosen: Set<String>,
    listed: Set<String> = emptySet(),
): List<LanguageOption> {
    val present = languages.map { (code, count) -> LanguageOption(code, count, code in chosen) }
    val absent =
        (chosen + listed - languages.map { it.first }.toSet())
            .sorted()
            .map { LanguageOption(it, 0, checked = it in chosen) }
    return present + absent
}

internal fun SearchFacets.qualityOptionsOf(chosen: Set<SearchQuality>) =
    qualities.map { (quality, count) -> QualityOption(quality, count, quality in chosen) }
