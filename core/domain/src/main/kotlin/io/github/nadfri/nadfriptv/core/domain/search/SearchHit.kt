package io.github.nadfri.nadfriptv.core.domain.search

import io.github.nadfri.nadfriptv.core.common.normalizedForMatching
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.SearchMatch

/** What the search reads in the name of a category: its language and the qualities it announces. */
data class CategoryFacts(val language: String?, val qualities: Set<SearchQuality>) {
    companion object {
        val None = CategoryFacts(null, emptySet())

        fun of(name: String) = CategoryFacts(CategoryLanguage.of(name), SearchQuality.of(ProviderTitle.parse(name)))
    }
}

/** What a match's own name tells, read once per title: its card title, its year and its qualities. */
data class TitleFacts(val title: String, val qualities: Set<SearchQuality>, val year: Int? = null) {
    /** The title without accents nor case, to compare it with what was typed. */
    val key: String = title.normalizedForMatching()

    companion object {
        fun of(name: String, knownYear: Int? = null): TitleFacts {
            val parts = ProviderTitle.parse(name, knownYear)
            return TitleFacts(parts.title, SearchQuality.of(parts), parts.year)
        }
    }
}

/** One search result, with all the order and the filters need. */
data class SearchHit(
    val match: SearchMatch,
    /** The title shown under the card. */
    val title: String,
    /** The year the provider gives, or the one its name ends with. */
    val year: Int?,
    /** Language of the match's category (see [CategoryLanguage]); null is « Sans langue ». */
    val language: String?,
    /** Qualities of the title's own name, or of its category's when the name says none. */
    val qualities: Set<SearchQuality>,
    /** A favourite or a title played lately: it comes first among results that match as well. */
    val boosted: Boolean,
    /** How well the title matches: see [SearchRanking]. */
    val tier: Int,
    /** [title] without accents nor case, for the A → Z order. */
    val sortKey: String = title.normalizedForMatching(),
) {
    companion object {
        /** [query] is what was typed, already normalised (`normalizedForMatching`). */
        fun of(
            match: SearchMatch,
            title: TitleFacts,
            category: CategoryFacts,
            query: String,
            boosted: Boolean,
        ) = SearchHit(
            match = match,
            title = title.title,
            year = title.year,
            language = category.language,
            qualities = title.qualities.ifEmpty { category.qualities },
            boosted = boosted,
            tier = SearchRanking.tier(title.key, query),
            sortKey = title.key,
        )
    }
}

/**
 * Order of the results: the titles that start with what was typed, then those with a word that starts
 * with it, then the rest (a match elsewhere in the provider's name). Among equals, favourites and titles
 * played lately first, then the best rated, then A → Z.
 */
object SearchRanking {
    const val STARTS = 0
    const val WORD_STARTS = 1
    const val ELSEWHERE = 2

    /** [title] and [query] already normalised (`normalizedForMatching`). */
    fun tier(title: String, query: String): Int =
        when {
            query.isEmpty() -> ELSEWHERE
            title.startsWith(query) -> STARTS
            " $title".contains(" $query") -> WORD_STARTS
            else -> ELSEWHERE
        }

    val order: Comparator<SearchHit> =
        compareBy<SearchHit> { it.tier }
            .thenBy { !it.boosted }
            .thenByDescending { it.match.rating ?: 0f }
            .thenBy { it.sortKey }
}
