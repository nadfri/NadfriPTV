package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The favourites in memory: [marked] holds what the sheets toggled, [favorites] and [history] what the list shows. */
class FakeFavoritesRepository : FavoritesRepository {
    val marked = MutableStateFlow<Set<Pair<ContentType, Long>>>(emptySet())
    val favorites = MutableStateFlow(Favorites())
    val history = MutableStateFlow<List<HistoryEntry>>(emptyList())

    override fun isFavorite(type: ContentType, contentId: Long): Flow<Boolean> =
        marked.map { (type to contentId) in it }

    override suspend fun setFavorite(playlistId: Long, type: ContentType, contentId: Long, favorite: Boolean) {
        marked.value = if (favorite) marked.value + (type to contentId) else marked.value - (type to contentId)
    }

    override fun favorites(playlistId: Long): Flow<Favorites> = favorites

    override fun favoriteIds(playlistId: Long, type: ContentType): Flow<Set<Long>> =
        marked.map { kept -> kept.filter { it.first == type }.map { it.second }.toSet() }

    override fun history(playlistId: Long): Flow<List<HistoryEntry>> = history
}
