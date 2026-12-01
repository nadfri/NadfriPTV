package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import io.github.nadfri.nadfriptv.core.database.entity.NewEpisodesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NewEpisodesDao {
    @Upsert
    suspend fun save(newEpisodes: NewEpisodesEntity)

    @Query("SELECT * FROM new_episodes WHERE seriesId = :seriesId")
    suspend fun get(seriesId: Long): NewEpisodesEntity?

    @Query("DELETE FROM new_episodes WHERE seriesId = :seriesId")
    suspend fun delete(seriesId: Long)

    /** The new episodes of every series of one playlist, for the badges. */
    @Query(
        """SELECT new_episodes.* FROM new_episodes
        JOIN series ON series.id = new_episodes.seriesId
        WHERE series.playlistId = :playlistId""",
    )
    fun observeForPlaylist(playlistId: Long): Flow<List<NewEpisodesEntity>>
}
