package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import io.github.nadfri.nadfriptv.core.database.entity.PlaylistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Insert
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("SELECT * FROM playlists ORDER BY createdAt, id")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun get(id: Long): PlaylistEntity?

    @Query("UPDATE playlists SET lastSyncAt = :syncedAt WHERE id = :id")
    suspend fun setLastSync(id: Long, syncedAt: Long)

    @Query("UPDATE playlists SET liveSyncAt = :syncedAt WHERE id = :id")
    suspend fun setLiveSync(id: Long, syncedAt: Long)

    @Query("UPDATE playlists SET movieSyncAt = :syncedAt WHERE id = :id")
    suspend fun setMovieSync(id: Long, syncedAt: Long)

    @Query("UPDATE playlists SET seriesSyncAt = :syncedAt WHERE id = :id")
    suspend fun setSeriesSync(id: Long, syncedAt: Long)

    /** Deletes the playlist and its catalogue (cascade), search rows included. */
    @Transaction
    suspend fun delete(id: Long) {
        deleteChannelSearch(id)
        deleteMovieSearch(id)
        deleteSeriesSearch(id)
        deletePlaylist(id)
    }

    @Query("DELETE FROM channels_fts WHERE rowid IN (SELECT id FROM channels WHERE playlistId = :id)")
    suspend fun deleteChannelSearch(id: Long)

    @Query("DELETE FROM movies_fts WHERE rowid IN (SELECT id FROM movies WHERE playlistId = :id)")
    suspend fun deleteMovieSearch(id: Long)

    @Query("DELETE FROM series_fts WHERE rowid IN (SELECT id FROM series WHERE playlistId = :id)")
    suspend fun deleteSeriesSearch(id: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)
}
