package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.common.normalizedForMatching
import io.github.nadfri.nadfriptv.core.database.FtsQuery
import io.github.nadfri.nadfriptv.core.database.dao.CategoryDao
import io.github.nadfri.nadfriptv.core.database.dao.FavoriteDao
import io.github.nadfri.nadfriptv.core.database.dao.SearchDao
import io.github.nadfri.nadfriptv.core.database.dao.SearchRow
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.model.SearchMatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** A title as the search knows it apart from the others: its kind and its id. */
data class SearchKey(val kind: SearchKind, val id: Long)

/** What the search page reads, all from the local database. An interface so its ViewModel is tested with fakes. */
interface SearchRepository {
    /**
     * The channels, films and series whose name has a word starting with each word of [text], accents and
     * case ignored; at most [limit] of each kind, the best matches kept (see `SearchDao`).
     */
    suspend fun search(playlistId: Long, text: String, limit: Int): List<SearchMatch>

    /** The categories of every kind: their names tell the language and the quality of their titles. */
    fun categories(playlistId: Long): Flow<List<Category>>

    /** Favourites and titles played lately: they come first among results that match as well. */
    fun boosted(playlistId: Long): Flow<Set<SearchKey>>

    /** The languages the search shows from now on; null goes back to the default. */
    suspend fun saveLanguages(languages: Set<String>?)
}

internal class RoomSearchRepository
    @Inject
    constructor(
        private val search: SearchDao,
        private val categories: CategoryDao,
        private val favorites: FavoriteDao,
        private val history: WatchHistoryRepository,
        private val preferences: UserPreferencesDataSource,
    ) : SearchRepository {
        override suspend fun search(playlistId: Long, text: String, limit: Int): List<SearchMatch> {
            val query = FtsQuery.from(text) ?: return emptyList()
            val typed = text.normalizedForMatching()
            val start = "$typed%"
            val wordStart = "% $typed%"
            return search.channels(playlistId, query, start, wordStart, limit).map { it.toMatch(SearchKind.CHANNEL) } +
                search.movies(playlistId, query, start, wordStart, limit).map { it.toMatch(SearchKind.MOVIE) } +
                search.series(playlistId, query, start, wordStart, limit).map { it.toMatch(SearchKind.SERIES) }
        }

        override fun categories(playlistId: Long): Flow<List<Category>> {
            val byKind = SearchKind.entries.map { kind -> categories.observe(playlistId, kind.contentType) }
            return combine(byKind) { lists -> lists.flatMap { list -> list.map { it.toModel() } } }
        }

        override fun boosted(playlistId: Long): Flow<Set<SearchKey>> {
            val kept =
                SearchKind.entries.map { kind ->
                    favorites.observeIds(playlistId, kind.contentType).map { ids -> ids.map { SearchKey(kind, it) } }
                }
            val played =
                listOf(
                    history.recentChannels(playlistId, RECENT).map { list ->
                        list.map { SearchKey(SearchKind.CHANNEL, it.id) }
                    },
                    history.recentMovies(playlistId, RECENT).map { list ->
                        list.map { SearchKey(SearchKind.MOVIE, it.id) }
                    },
                    history.recentSeries(playlistId, RECENT).map { list ->
                        list.map { SearchKey(SearchKind.SERIES, it.id) }
                    },
                )
            return combine(kept + played) { lists -> lists.flatMap { it }.toSet() }.distinctUntilChanged()
        }

        override suspend fun saveLanguages(languages: Set<String>?) {
            preferences.update { it.copy(searchLanguages = languages) }
        }

        private fun SearchRow.toMatch(kind: SearchKind) =
            SearchMatch(kind, id, name, imageUrl, rating?.takeIf { it > 0f }, year, categoryRemoteId)

        private companion object {
            /** Titles played lately that count as « vus » for the order of the results. */
            const val RECENT = 100
        }
    }
