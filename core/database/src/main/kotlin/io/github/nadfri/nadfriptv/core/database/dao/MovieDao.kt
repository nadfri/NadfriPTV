package io.github.nadfri.nadfriptv.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import io.github.nadfri.nadfriptv.core.database.entity.MovieDetailsEntity
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao : CatalogTableDao<MovieEntity>, SearchIndexDao {
    @Query("SELECT id, remoteId, contentHash FROM movies WHERE playlistId = :playlistId")
    override suspend fun syncKeys(playlistId: Long): List<SyncKey>

    @Insert
    override suspend fun insertAll(items: List<MovieEntity>): List<Long>

    @Update
    override suspend fun updateAll(items: List<MovieEntity>)

    @Query("DELETE FROM movies WHERE id IN (:ids)")
    override suspend fun deleteByIds(ids: List<Long>)

    @Query("INSERT INTO movies_fts(rowid, name) SELECT id, name FROM movies WHERE id IN (:ids)")
    override suspend fun addToSearch(ids: List<Long>)

    @Query("DELETE FROM movies_fts WHERE rowid IN (:ids)")
    override suspend fun removeFromSearch(ids: List<Long>)

    @Query("INSERT INTO movies_fts(rowid, name) SELECT id, name FROM movies WHERE playlistId = :playlistId")
    override suspend fun rebuildSearch(playlistId: Long)

    @Query(
        """SELECT * FROM movies WHERE playlistId = :playlistId AND categoryRemoteId = :categoryRemoteId
        ORDER BY addedAt DESC, id DESC""",
    )
    fun observeByCategory(playlistId: Long, categoryRemoteId: String): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE playlistId = :playlistId ORDER BY addedAt DESC, id DESC LIMIT :limit")
    fun observeRecentlyAdded(playlistId: Long, limit: Int): Flow<List<MovieEntity>>

    /** The films played lately (« Vus récemment »), the latest first. */
    @Query(
        """SELECT movies.* FROM movies JOIN playback_positions
        ON playback_positions.contentType = 'MOVIE' AND playback_positions.contentId = movies.id
        WHERE movies.playlistId = :playlistId ORDER BY playback_positions.updatedAt DESC LIMIT :limit""",
    )
    fun observeRecentlyWatched(playlistId: Long, limit: Int): Flow<List<MovieEntity>>

    @Query(
        """SELECT * FROM movies WHERE playlistId = :playlistId AND rating > 0
        ORDER BY rating DESC, addedAt DESC, id DESC LIMIT :limit""",
    )
    fun observeTopRated(playlistId: Long, limit: Int): Flow<List<MovieEntity>>

    // Category grids, one query per sort (SPEC-UX § 9); missing dates or ratings come last.

    @Query(PAGE_NEWEST)
    fun pageNewest(playlistId: Long, categoryRemoteIds: List<String>): PagingSource<Int, MovieEntity>

    @Query(
        """SELECT * FROM movies WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)
        ORDER BY rating DESC, addedAt DESC, id DESC""",
    )
    fun pageTopRated(playlistId: Long, categoryRemoteIds: List<String>): PagingSource<Int, MovieEntity>

    @Query(
        """SELECT * FROM movies WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)
        ORDER BY sortName, id""",
    )
    fun pageAlphabetical(playlistId: Long, categoryRemoteIds: List<String>): PagingSource<Int, MovieEntity>

    // Every category at once (« Voir tout » on Home).

    @Query("SELECT * FROM movies WHERE playlistId = :playlistId ORDER BY addedAt DESC, id DESC")
    fun pageAllNewest(playlistId: Long): PagingSource<Int, MovieEntity>

    @Query(
        """SELECT * FROM movies WHERE playlistId = :playlistId AND rating > 0
        ORDER BY rating DESC, addedAt DESC, id DESC""",
    )
    fun pageAllTopRated(playlistId: Long): PagingSource<Int, MovieEntity>

    /** How many titles [pageAllNewest] lists: the count on the « Voir tout » card of Home. */
    @Query("SELECT COUNT(*) FROM movies WHERE playlistId = :playlistId")
    fun observeTotal(playlistId: Long): Flow<Int>

    /** How many titles [pageAllTopRated] lists. */
    @Query("SELECT COUNT(*) FROM movies WHERE playlistId = :playlistId AND rating > 0")
    fun observeRatedTotal(playlistId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM movies WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)")
    fun observeCount(playlistId: Long, categoryRemoteIds: List<String>): Flow<Int>

    @Query("SELECT * FROM movies WHERE id = :id")
    fun observe(id: Long): Flow<MovieEntity?>

    /** Best rated of the same category, for « Dans la même veine ». */
    @Query(
        """SELECT * FROM movies WHERE playlistId = :playlistId AND categoryRemoteId = :categoryRemoteId
        AND id != :exceptId
        ORDER BY rating DESC, addedAt DESC, id DESC LIMIT :limit""",
    )
    fun observeSimilar(playlistId: Long, categoryRemoteId: String, exceptId: Long, limit: Int): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE id = :id")
    suspend fun get(id: Long): MovieEntity?

    @Query("SELECT COUNT(*) FROM movies WHERE playlistId = :playlistId")
    suspend fun count(playlistId: Long): Int

    @Query(
        """SELECT movies.* FROM movies JOIN movies_fts ON movies.id = movies_fts.rowid
        WHERE movies_fts MATCH :query AND movies.playlistId = :playlistId ORDER BY movies.name LIMIT :limit""",
    )
    suspend fun search(playlistId: Long, query: String, limit: Int): List<MovieEntity>

    /** The sheet kept from the last opening, null when it was never opened. */
    @Query("SELECT * FROM movie_details WHERE movieId = :movieId")
    suspend fun details(movieId: Long): MovieDetailsEntity?

    @Upsert
    suspend fun saveDetails(details: MovieDetailsEntity)

    companion object {
        /**
         * Newest first in one merged category (several provider categories). Without `INDEXED BY`, SQLite
         * walks the whole table by date and filters on the category as soon as the list has two of them:
         * a category of 100 titles read the 37 000 of the playlist, 100 times slower.
         */
        const val PAGE_NEWEST =
            """SELECT * FROM movies INDEXED BY index_movies_playlistId_categoryRemoteId_addedAt
            WHERE playlistId = :playlistId AND categoryRemoteId IN (:categoryRemoteIds)
            ORDER BY addedAt DESC, id DESC"""
    }
}
