package io.github.nadfri.nadfriptv.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import io.github.nadfri.nadfriptv.core.database.entity.SeriesDetailsEntity
import io.github.nadfri.nadfriptv.core.database.entity.SeriesEntity
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import kotlinx.coroutines.flow.Flow

internal const val SERIES_IS_FOLLOWED =
    """(series.id IN (SELECT contentId FROM favorites WHERE contentType = 'SERIES' AND playlistId = :playlistId)
        OR series.id IN (
            SELECT episodes.seriesId FROM playback_positions
            JOIN episodes ON episodes.id = playback_positions.contentId
            WHERE playback_positions.contentType = 'SERIES'
        ))"""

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

    /** The series one episode of which was played lately (« Vus récemment »), the latest first. */
    @Query(
        """SELECT series.* FROM series JOIN episodes ON episodes.seriesId = series.id
        JOIN playback_positions
        ON playback_positions.contentType = 'SERIES' AND playback_positions.contentId = episodes.id
        WHERE series.playlistId = :playlistId GROUP BY series.id
        ORDER BY MAX(playback_positions.updatedAt) DESC LIMIT :limit""",
    )
    fun observeRecentlyWatched(playlistId: Long, limit: Int): Flow<List<SeriesEntity>>

    @Query(
        """SELECT * FROM series WHERE playlistId = :playlistId AND rating > 0
        ORDER BY rating DESC, lastModifiedAt DESC, id DESC LIMIT :limit""",
    )
    fun observeTopRated(playlistId: Long, limit: Int): Flow<List<SeriesEntity>>

    // Category grids, one query per sort (SPEC-UX § 9); missing dates or ratings come last.

    @Query(PAGE_NEWEST)
    fun pageNewest(playlistId: Long, categoryRemoteIds: List<String>): PagingSource<Int, SeriesEntity>

    @Query(
        """SELECT * FROM series WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)
        ORDER BY rating DESC, lastModifiedAt DESC, id DESC""",
    )
    fun pageTopRated(playlistId: Long, categoryRemoteIds: List<String>): PagingSource<Int, SeriesEntity>

    @Query(
        """SELECT * FROM series WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)
        ORDER BY sortName, id""",
    )
    fun pageAlphabetical(playlistId: Long, categoryRemoteIds: List<String>): PagingSource<Int, SeriesEntity>

    // Every category at once (« Voir tout » on Home).

    @Query("SELECT * FROM series WHERE playlistId = :playlistId ORDER BY lastModifiedAt DESC, id DESC")
    fun pageAllNewest(playlistId: Long): PagingSource<Int, SeriesEntity>

    @Query(
        """SELECT * FROM series WHERE playlistId = :playlistId AND rating > 0
        ORDER BY rating DESC, lastModifiedAt DESC, id DESC""",
    )
    fun pageAllTopRated(playlistId: Long): PagingSource<Int, SeriesEntity>

    /** How many titles [pageAllNewest] lists: the count on the « Voir tout » card of Home. */
    @Query("SELECT COUNT(*) FROM series WHERE playlistId = :playlistId")
    fun observeTotal(playlistId: Long): Flow<Int>

    /** How many titles [pageAllTopRated] lists. */
    @Query("SELECT COUNT(*) FROM series WHERE playlistId = :playlistId AND rating > 0")
    fun observeRatedTotal(playlistId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM series WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)")
    fun observeCount(playlistId: Long, categoryRemoteIds: List<String>): Flow<Int>

    @Query("SELECT * FROM series WHERE id = :id")
    fun observe(id: Long): Flow<SeriesEntity?>

    /** Best rated of the same category, for « Dans la même veine ». */
    @Query(
        """SELECT * FROM series WHERE playlistId = :playlistId AND categoryRemoteId = :categoryRemoteId
        AND id != :exceptId
        ORDER BY rating DESC, lastModifiedAt DESC, id DESC LIMIT :limit""",
    )
    fun observeSimilar(playlistId: Long, categoryRemoteId: String, exceptId: Long, limit: Int): Flow<List<SeriesEntity>>

    @Query("SELECT * FROM series WHERE id = :id")
    suspend fun get(id: Long): SeriesEntity?

    @Query("SELECT COUNT(*) FROM series WHERE playlistId = :playlistId")
    suspend fun count(playlistId: Long): Int

    @Query(
        """SELECT series.* FROM series JOIN series_fts ON series.id = series_fts.rowid
        WHERE series_fts MATCH :query AND series.playlistId = :playlistId ORDER BY series.name LIMIT :limit""",
    )
    suspend fun search(playlistId: Long, query: String, limit: Int): List<SeriesEntity>

    /** The sheet kept from the last opening, null when it was never opened. */
    @Query("SELECT * FROM series_details WHERE seriesId = :seriesId")
    suspend fun details(seriesId: Long): SeriesDetailsEntity?

    @Upsert
    suspend fun saveDetails(details: SeriesDetailsEntity)

    /**
     * Seasons of the series whose episodes are kept, that is whose sheet was opened: the provider's list
     * of series says nothing about them. Specials (season 0) are not counted.
     */
    @Query(
        """SELECT episodes.seriesId AS seriesId, COUNT(DISTINCT episodes.season) AS seasons
        FROM episodes JOIN series ON series.id = episodes.seriesId
        WHERE series.playlistId = :playlistId AND episodes.season > 0 GROUP BY episodes.seriesId""",
    )
    fun observeSeasonCounts(playlistId: Long): Flow<List<SeasonCount>>

    /**
     * Series the user follows in one playlist: kept in Favoris, or with an episode started. Their
     * episodes are checked after each update, for the « nouveaux épisodes » badges.
     */
    @Query("SELECT id FROM series WHERE playlistId = :playlistId AND " + SERIES_IS_FOLLOWED + " LIMIT :limit")
    suspend fun followedIds(playlistId: Long, limit: Int): List<Long>

    @Query("SELECT id FROM series WHERE playlistId = :playlistId AND " + SERIES_IS_FOLLOWED)
    fun observeFollowedIds(playlistId: Long): Flow<List<Long>>

    companion object {
        /** Newest first in one merged category: see `MovieDao.PAGE_NEWEST` for why the index is named. */
        const val PAGE_NEWEST =
            """SELECT * FROM series INDEXED BY index_series_playlistId_categoryRemoteId_lastModifiedAt
            WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)
            ORDER BY lastModifiedAt DESC, id DESC"""
    }
}

/** How many seasons the kept episodes of one series cover. */
data class SeasonCount(val seriesId: Long, val seasons: Int)
