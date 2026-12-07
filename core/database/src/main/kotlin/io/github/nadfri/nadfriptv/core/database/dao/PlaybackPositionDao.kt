package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.github.nadfri.nadfriptv.core.database.entity.PlaybackPositionEntity
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybackPositionDao {
    @Upsert
    suspend fun save(position: PlaybackPositionEntity)

    @Query("SELECT * FROM playback_positions WHERE contentType = :type AND contentId = :contentId")
    suspend fun get(type: ContentType, contentId: Long): PlaybackPositionEntity?

    /** Films and episodes only: a channel's position only says when it was last watched. */
    @Query("SELECT * FROM playback_positions WHERE contentType != 'LIVE' ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PlaybackPositionEntity>>

    /** Every position of one kind of content: a few hundred rows at most, read for a whole grid. */
    @Query("SELECT * FROM playback_positions WHERE contentType = :type")
    fun observeOfType(type: ContentType): Flow<List<PlaybackPositionEntity>>

    @Query("SELECT * FROM playback_positions WHERE contentType = :type AND contentId = :contentId")
    fun observe(type: ContentType, contentId: Long): Flow<PlaybackPositionEntity?>

    /** Positions of the episodes of one series, for the « vu » marks and the resume button. */
    @Query(
        """SELECT playback_positions.* FROM playback_positions
        JOIN episodes ON episodes.id = playback_positions.contentId
        WHERE playback_positions.contentType = 'SERIES' AND episodes.seriesId = :seriesId""",
    )
    fun observeForSeries(seriesId: Long): Flow<List<PlaybackPositionEntity>>
}
