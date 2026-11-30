package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import kotlinx.coroutines.flow.Flow

@Dao
interface SeriesDao : CatalogTableDao<SeriesEntity>, SearchIndexDao {
    @Query("SELECT id, remoteId, contentHash FROM series WHERE playlistId = :playlistId")
    override suspend fun syncKeys(playlistId: Long): List<SyncKey>

    @Insert
    override suspend fun insertAll(items: List<SeriesEntity>): List<Long>

    @Update
    override suspend fun updateAll(items: List<SeriesEntity>)

    @Query("DELETE FROM series WHERE id IN (:ids)")
    override suspend fun deleteByIds(ids: List<Long>)

    @Query("INSERT INTO series_fts(rowid, name) SELECT id, name FROM series WHERE id IN (:ids)")
    override suspend fun addToSearch(ids: List<Long>)

    @Query("DELETE FROM series_fts WHERE rowid IN (:ids)")
    override suspend fun removeFromSearch(ids: List<Long>)

    @Query("INSERT INTO series_fts(rowid, name) SELECT id, name FROM series WHERE playlistId = :playlistId")
    override suspend fun rebuildSearch(playlistId: Long)

    @Query(
        """SELECT * FROM series WHERE playlistId = :playlistId AND categoryRemoteId = :categoryRemoteId
        ORDER BY lastModifiedAt DESC, id DESC""",
    )
    fun observeByCategory(playlistId: Long, categoryRemoteId: String): Flow<List<SeriesEntity>>

    @Query("SELECT * FROM series WHERE playlistId = :playlistId ORDER BY lastModifiedAt DESC, id DESC LIMIT :limit")
    fun observeRecentlyUpdated(playlistId: Long, limit: Int): Flow<List<SeriesEntity>>

    @Query(
        """SELECT * FROM series WHERE playlistId = :playlistId AND rating > 0
        ORDER BY rating DESC, lastModifiedAt DESC, id DESC LIMIT :limit""",
    )
    fun observeTopRated(playlistId: Long, limit: Int): Flow<List<SeriesEntity>>

    @Query("SELECT * FROM series WHERE id = :id")
    suspend fun get(id: Long): SeriesEntity?

    @Query("SELECT COUNT(*) FROM series WHERE playlistId = :playlistId")
    suspend fun count(playlistId: Long): Int

    @Query(
        """SELECT series.* FROM series JOIN series_fts ON series.id = series_fts.rowid
        WHERE series_fts MATCH :query AND series.playlistId = :playlistId ORDER BY series.name LIMIT :limit""",
    )
    suspend fun search(playlistId: Long, query: String, limit: Int): List<SeriesEntity>
}
