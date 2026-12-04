package io.github.nadfri.nadfriptv.core.data.repository

import androidx.paging.PagingData
import androidx.paging.map
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.FavoriteDao
import io.github.nadfri.nadfriptv.core.database.entity.FavoriteEntity
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The favourites, latest additions first. */
data class Favorites(
    val movies: List<Movie> = emptyList(),
    val series: List<Series> = emptyList(),
    val channels: List<Channel> = emptyList(),
)

/**
 * What the Favoris screen shows: the titles and channels the user keeps, and what they played lately.
 * An interface so screens are tested with fakes.
 */
interface FavoritesRepository {
    fun isFavorite(type: ContentType, contentId: Long): Flow<Boolean>

    suspend fun setFavorite(playlistId: Long, type: ContentType, contentId: Long, favorite: Boolean)

    fun favorites(playlistId: Long): Flow<Favorites>

    fun favoriteChannels(playlistId: Long): Flow<List<Channel>>

    fun favoriteMovies(playlistId: Long): Flow<PagingData<Movie>>

    fun favoriteSeries(playlistId: Long): Flow<PagingData<Series>>

    fun favoriteTitleCount(playlistId: Long, type: ContentType): Flow<Int>

    /** The ids of the kept titles or channels of one [type], for the hearts on posters and rows. */
    fun favoriteIds(playlistId: Long, type: ContentType): Flow<Set<Long>>

    /** Latest playback positions first, with the movie or episode each one refers to. */
    fun history(playlistId: Long): Flow<List<HistoryEntry>>
}

internal class RoomFavoritesRepository
    @Inject
    constructor(
        private val favorites: FavoriteDao,
        private val watched: WatchHistoryRepository,
        private val clock: Clock,
    ) : FavoritesRepository {
        override fun history(playlistId: Long) = watched.recent(playlistId)

        override fun isFavorite(type: ContentType, contentId: Long) = favorites.observeIsFavorite(type, contentId)

        override suspend fun setFavorite(playlistId: Long, type: ContentType, contentId: Long, favorite: Boolean) {
            if (favorite) {
                favorites.add(FavoriteEntity(type, contentId, playlistId, clock.now()))
            } else {
                favorites.remove(type, contentId)
            }
        }

        override fun favoriteIds(playlistId: Long, type: ContentType): Flow<Set<Long>> =
            favorites.observeIds(playlistId, type).map { it.toSet() }.distinctUntilChanged()

        override fun favorites(playlistId: Long): Flow<Favorites> =
            combine(
                favorites.observeMovies(playlistId).map { list -> list.map { it.toModel() } },
                favorites.observeSeries(playlistId).map { list -> list.map { it.toModel() } },
                favoriteChannels(playlistId),
                ::Favorites,
            )

        override fun favoriteChannels(playlistId: Long) =
            favorites.observeChannels(playlistId).map { list -> list.map { it.toModel() } }

        override fun favoriteMovies(playlistId: Long) =
            vodPages { favorites.pageMovies(playlistId) }.map { page -> page.map { it.toModel() } }

        override fun favoriteSeries(playlistId: Long) =
            vodPages { favorites.pageSeries(playlistId) }.map { page -> page.map { it.toModel() } }

        override fun favoriteTitleCount(playlistId: Long, type: ContentType) =
            when (type) {
                ContentType.MOVIE -> favorites.observeMovieCount(playlistId)
                ContentType.SERIES -> favorites.observeSeriesCount(playlistId)
                ContentType.LIVE -> error("Live channels are not in the movie and series grids")
            }
    }
