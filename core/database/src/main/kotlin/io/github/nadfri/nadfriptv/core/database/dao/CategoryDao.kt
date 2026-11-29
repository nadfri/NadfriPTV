package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.nadfri.nadfriptv.core.database.entity.CategoryEntity
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT id, remoteId, contentHash FROM categories WHERE playlistId = :playlistId AND type = :type")
    suspend fun syncKeys(playlistId: Long, type: ContentType): List<SyncKey>

    @Insert
    suspend fun insertAll(items: List<CategoryEntity>): List<Long>

    @Update
    suspend fun updateAll(items: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM categories WHERE playlistId = :playlistId AND type = :type ORDER BY position, id")
    fun observe(playlistId: Long, type: ContentType): Flow<List<CategoryEntity>>
}
