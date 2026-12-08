package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.common.normalizedForMatching
import io.github.nadfri.nadfriptv.core.data.repository.SearchKey
import io.github.nadfri.nadfriptv.core.data.repository.SearchRepository
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.SearchMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Titles searched in memory: a name matches when each typed word starts one of its words. */
class FakeSearchRepository : SearchRepository {
    val matches = MutableStateFlow<List<SearchMatch>>(emptyList())
    val categories = MutableStateFlow<List<Category>>(emptyList())
    val boosted = MutableStateFlow<Set<SearchKey>>(emptySet())

    /** The texts searched, in order: the debounce leaves out what was typed in between. */
    val searched = mutableListOf<String>()

    /** The languages saved last; [NOT_SAVED] until the search saves some. */
    var savedLanguages: Set<String>? = NOT_SAVED

    override suspend fun search(playlistId: Long, text: String, limit: Int): List<SearchMatch> {
        searched += text
        val typed = text.normalizedForMatching().split(' ').filter { it.isNotEmpty() }
        if (typed.isEmpty()) return emptyList()
        return matches.value
            .filter { match ->
                val words = match.name.normalizedForMatching().split(' ')
                typed.all { part -> words.any { it.startsWith(part) } }
            }.groupBy { it.kind }
            .values
            .flatMap { it.take(limit) }
    }

    override fun categories(playlistId: Long): Flow<List<Category>> = categories

    override fun boosted(playlistId: Long): Flow<Set<SearchKey>> = boosted

    override suspend fun saveLanguages(languages: Set<String>?) {
        savedLanguages = languages
    }

    companion object {
        val NOT_SAVED = setOf("<not saved>")
    }
}
