package io.github.nadfri.nadfriptv.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.FavoriteEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow

private const val MOVIE_FAVORITES = """FROM favorites JOIN movies ON movies.id = favorites.contentId
    WHERE favorites.playlistId = :playlistId AND favorites.contentType = 'MOVIE'"""
private const val SERIES_FAVORITES = """FROM favorites JOIN series ON series.id = favorites.contentId
    WHERE favorites.playlistId = :playlistId AND favorites.contentType = 'SERIES'"""
private const val FAVORITE_ORDER = " ORDER BY favorites.addedAt DESC, favorites.contentId DESC"

@Dao
interface FavoriteDao {
    @Upsert
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE contentType = :type AND contentId = :contentId")
    suspend fun remove(type: ContentType, contentId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE contentType = :type AND contentId = :contentId)")
    fun observeIsFavorite(type: ContentType, contentId: Long): Flow<Boolean>

    /** What a grid needs to put a heart on the kept titles. */
    @Query("SELECT contentId FROM favorites WHERE playlistId = :playlistId AND contentType = :type")
    fun observeIds(playlistId: Long, type: ContentType): Flow<List<Long>>

    /** Latest additions first. */
    @Query("SELECT movies.* " + MOVIE_FAVORITES + FAVORITE_ORDER)
    fun observeMovies(playlistId: Long): Flow<List<MovieEntity>>

    @Query("SELECT series.* " + SERIES_FAVORITES + FAVORITE_ORDER)
    fun observeSeries(playlistId: Long): Flow<List<SeriesEntity>>

    @Query("SELECT movies.* " + MOVIE_FAVORITES + FAVORITE_ORDER)
    fun pageMovies(playlistId: Long): PagingSource<Int, MovieEntity>

    @Query("SELECT series.* " + SERIES_FAVORITES + FAVORITE_ORDER)
    fun pageSeries(playlistId: Long): PagingSource<Int, SeriesEntity>

    @Query("SELECT COUNT(*) " + MOVIE_FAVORITES)
    fun observeMovieCount(playlistId: Long): Flow<Int>

    @Query("SELECT COUNT(*) " + SERIES_FAVORITES)
    fun observeSeriesCount(playlistId: Long): Flow<Int>

    @Query(
        """SELECT channels.* FROM favorites JOIN channels ON channels.id = favorites.contentId
        WHERE favorites.playlistId = :playlistId AND favorites.contentType = 'LIVE'
        ORDER BY favorites.addedAt DESC""",
    )
    fun observeChannels(playlistId: Long): Flow<List<ChannelEntity>>
}
