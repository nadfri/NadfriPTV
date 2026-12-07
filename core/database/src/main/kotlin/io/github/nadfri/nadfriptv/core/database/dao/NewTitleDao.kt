package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.nadfri.nadfriptv.core.database.entity.NewTitleEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow

@Dao
interface NewTitleDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(titles: List<NewTitleEntity>)

    /** Ids of the titles of one [type] that appeared since [since]. */
    @Query(
        """SELECT contentId FROM new_titles
        WHERE playlistId = :playlistId AND contentType = :type AND discoveredAt >= :since""",
    )
    fun observeIds(playlistId: Long, type: ContentType, since: Long): Flow<List<Long>>

    @Query("DELETE FROM new_titles WHERE discoveredAt < :before")
    suspend fun deleteBefore(before: Long)
}
