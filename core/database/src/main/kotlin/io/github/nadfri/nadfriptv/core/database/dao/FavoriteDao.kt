package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.FavoriteEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow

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
    @Query(
        """SELECT movies.* FROM favorites JOIN movies ON movies.id = favorites.contentId
        WHERE favorites.playlistId = :playlistId AND favorites.contentType = 'MOVIE'
        ORDER BY favorites.addedAt DESC""",
    )
    fun observeMovies(playlistId: Long): Flow<List<MovieEntity>>

    @Query(
        """SELECT series.* FROM favorites JOIN series ON series.id = favorites.contentId
        WHERE favorites.playlistId = :playlistId AND favorites.contentType = 'SERIES'
        ORDER BY favorites.addedAt DESC""",
    )
    fun observeSeries(playlistId: Long): Flow<List<SeriesEntity>>

    @Query(
        """SELECT channels.* FROM favorites JOIN channels ON channels.id = favorites.contentId
        WHERE favorites.playlistId = :playlistId AND favorites.contentType = 'LIVE'
        ORDER BY favorites.addedAt DESC""",
    )
    fun observeChannels(playlistId: Long): Flow<List<ChannelEntity>>
}
