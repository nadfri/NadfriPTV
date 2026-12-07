package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.nadfri.nadfriptv.core.database.entity.ChannelEntity
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao : CatalogTableDao<ChannelEntity>, SearchIndexDao {
    @Query("SELECT id, remoteId, contentHash FROM channels WHERE playlistId = :playlistId")
    override suspend fun syncKeys(playlistId: Long): List<SyncKey>

    @Insert
    override suspend fun insertAll(items: List<ChannelEntity>): List<Long>

    @Update
    override suspend fun updateAll(items: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE id IN (:ids)")
    override suspend fun deleteByIds(ids: List<Long>)

    @Query("INSERT INTO channels_fts(rowid, name) SELECT id, name FROM channels WHERE id IN (:ids)")
    override suspend fun addToSearch(ids: List<Long>)

    @Query("DELETE FROM channels_fts WHERE rowid IN (:ids)")
    override suspend fun removeFromSearch(ids: List<Long>)

    @Query("INSERT INTO channels_fts(rowid, name) SELECT id, name FROM channels WHERE playlistId = :playlistId")
    override suspend fun rebuildSearch(playlistId: Long)

    @Query(
        """SELECT * FROM channels WHERE playlistId = :playlistId AND categoryRemoteId = :categoryRemoteId
        ORDER BY number IS NULL, number, id""",
    )
    fun observeByCategory(playlistId: Long, categoryRemoteId: String): Flow<List<ChannelEntity>>

    /** Channels of several categories (the quality variants of one category), in list order. */
    @Query(
        """SELECT * FROM channels WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)
        ORDER BY number IS NULL, number, id""",
    )
    fun observeByCategories(playlistId: Long, categoryRemoteIds: List<String>): Flow<List<ChannelEntity>>

    /** The channels played lately (« Vus récemment »), the latest first. */
    @Query(
        """SELECT channels.* FROM channels JOIN playback_positions
        ON playback_positions.contentType = 'LIVE' AND playback_positions.contentId = channels.id
        WHERE channels.playlistId = :playlistId ORDER BY playback_positions.updatedAt DESC LIMIT :limit""",
    )
    fun observeRecentlyWatched(playlistId: Long, limit: Int): Flow<List<ChannelEntity>>

    /** Guide ids the playlist's channels use: the guide update keeps only their programmes. */
    @Query("SELECT DISTINCT epgChannelId FROM channels WHERE playlistId = :playlistId AND epgChannelId IS NOT NULL")
    suspend fun epgChannelIds(playlistId: Long): List<String>

    @Query("SELECT * FROM channels WHERE id = :id")
    suspend fun get(id: Long): ChannelEntity?

    @Query("SELECT COUNT(*) FROM channels WHERE playlistId = :playlistId")
    suspend fun count(playlistId: Long): Int

    /** [query] is an FTS expression built by [FtsQuery]. */
    @Query(
        """SELECT channels.* FROM channels JOIN channels_fts ON channels.id = channels_fts.rowid
        WHERE channels_fts MATCH :query AND channels.playlistId = :playlistId ORDER BY channels.name LIMIT :limit""",
    )
    suspend fun search(playlistId: Long, query: String, limit: Int): List<ChannelEntity>
}
