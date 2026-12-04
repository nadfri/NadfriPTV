package io.github.nadfri.nadfriptv.core.testing.repository

import androidx.paging.PagingData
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

    override fun favoriteChannels(playlistId: Long) = favorites.map { it.channels }

    override fun favoriteMovies(playlistId: Long) =
        favorites.map { kept -> PagingData.from(kept.movies.filter { it.playlistId == playlistId }) }

    override fun favoriteSeries(playlistId: Long) =
        favorites.map { kept -> PagingData.from(kept.series.filter { it.playlistId == playlistId }) }

    override fun favoriteTitleCount(playlistId: Long, type: ContentType) =
        favorites.map { kept ->
            when (type) {
                ContentType.MOVIE -> kept.movies.count { it.playlistId == playlistId }
                ContentType.SERIES -> kept.series.count { it.playlistId == playlistId }
                ContentType.LIVE -> error("Live channels are not in the movie and series grids")
            }
        }

    override fun favoriteIds(playlistId: Long, type: ContentType): Flow<Set<Long>> =
        marked.map { kept -> kept.filter { it.first == type }.map { it.second }.toSet() }

    override fun history(playlistId: Long): Flow<List<HistoryEntry>> = history
}
