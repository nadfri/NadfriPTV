package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Upsert
import io.github.nadfri.nadfriptv.core.database.entity.NewEpisodesEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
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

    /** The followed series of one playlist that have new episodes, the latest found first. */
    @Query(
        """SELECT series.*, new_episodes.* FROM new_episodes
        JOIN series ON series.id = new_episodes.seriesId
        WHERE series.playlistId = :playlistId AND """ + SERIES_IS_FOLLOWED +
            " ORDER BY new_episodes.detectedAt DESC, series.sortName",
    )
    fun observeSeriesForPlaylist(playlistId: Long): Flow<List<SeriesWithNewEpisodes>>
}

/** A series and what came out in it. */
data class SeriesWithNewEpisodes(
    @Embedded val series: SeriesEntity,
    @Embedded val newEpisodes: NewEpisodesEntity,
)
