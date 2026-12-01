package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.nadfri.nadfriptv.core.database.entity.EpisodeEntity
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import kotlinx.coroutines.flow.Flow

@Dao
interface EpisodeDao : CatalogTableDao<EpisodeEntity> {
    /** Episodes of every series of the playlist (M3U sync, where episodes come with the catalogue). */
    @Query(
        """SELECT episodes.id, episodes.remoteId, episodes.contentHash FROM episodes
        JOIN series ON episodes.seriesId = series.id WHERE series.playlistId = :playlistId""",
    )
    override suspend fun syncKeys(playlistId: Long): List<SyncKey>

    /** Episodes of one series (Xtream, where they are loaded when the series is opened). */
    @Query("SELECT id, remoteId, contentHash FROM episodes WHERE seriesId = :seriesId")
    suspend fun syncKeysOfSeries(seriesId: Long): List<SyncKey>

    @Insert
    override suspend fun insertAll(items: List<EpisodeEntity>): List<Long>

    @Update
    override suspend fun updateAll(items: List<EpisodeEntity>)

    @Query("DELETE FROM episodes WHERE id IN (:ids)")
    override suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM episodes WHERE seriesId = :seriesId ORDER BY season, number, id")
    fun observeForSeries(seriesId: Long): Flow<List<EpisodeEntity>>

    /** Season and number of every episode of a series, to tell which ones are new after an update. */
    @Query("SELECT season, number FROM episodes WHERE seriesId = :seriesId")
    suspend fun numbersOfSeries(seriesId: Long): List<EpisodeNumber>

    @Query("SELECT * FROM episodes WHERE id = :id")
    suspend fun get(id: Long): EpisodeEntity?
}

/** Season and number of one episode. */
data class EpisodeNumber(val season: Int, val number: Int)
