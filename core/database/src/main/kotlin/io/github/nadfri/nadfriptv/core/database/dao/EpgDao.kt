package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import io.github.nadfri.nadfriptv.core.database.entity.EpgProgramEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EpgDao {
    @Insert
    suspend fun insertAll(items: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE playlistId = :playlistId")
    suspend fun deleteForPlaylist(playlistId: Long)

    /**
     * Programmes of [epgChannelIds] that overlap [from, to), by channel then start. At most
     * [MAX_SQL_VARIABLES] - 3 ids per call.
     */
    @Query(
        """SELECT * FROM epg_programs WHERE playlistId = :playlistId AND epgChannelId IN (:epgChannelIds)
        AND endAt > :from AND startAt < :to ORDER BY epgChannelId, startAt""",
    )
    fun observeBetween(
        playlistId: Long,
        epgChannelIds: List<String>,
        from: Long,
        to: Long,
    ): Flow<List<EpgProgramEntity>>

    @Query("SELECT COUNT(*) FROM epg_programs WHERE playlistId = :playlistId")
    suspend fun count(playlistId: Long): Int
}
