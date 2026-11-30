package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.FavoriteDao
import io.github.nadfri.nadfriptv.core.database.entity.FavoriteEntity
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** « Ma liste », latest additions first. */
data class Favorites(
    val movies: List<Movie> = emptyList(),
    val series: List<Series> = emptyList(),
    val channels: List<Channel> = emptyList(),
)

/** The titles and channels the user keeps in « Ma liste ». An interface so screens are tested with fakes. */
interface FavoritesRepository {
    fun isFavorite(type: ContentType, contentId: Long): Flow<Boolean>

    suspend fun setFavorite(playlistId: Long, type: ContentType, contentId: Long, favorite: Boolean)

    fun favorites(playlistId: Long): Flow<Favorites>
}

internal class RoomFavoritesRepository
    @Inject
    constructor(
        private val favorites: FavoriteDao,
        private val clock: Clock,
    ) : FavoritesRepository {
        override fun isFavorite(type: ContentType, contentId: Long) = favorites.observeIsFavorite(type, contentId)

        override suspend fun setFavorite(playlistId: Long, type: ContentType, contentId: Long, favorite: Boolean) {
            if (favorite) {
                favorites.add(FavoriteEntity(type, contentId, playlistId, clock.now()))
            } else {
                favorites.remove(type, contentId)
            }
        }

        override fun favorites(playlistId: Long): Flow<Favorites> =
            combine(
                favorites.observeMovies(playlistId).map { list -> list.map { it.toModel() } },
                favorites.observeSeries(playlistId).map { list -> list.map { it.toModel() } },
                favorites.observeChannels(playlistId).map { list -> list.map { it.toModel() } },
                ::Favorites,
            )
    }
