package io.github.nadfri.nadfriptv.core.database.dao

import io.github.nadfri.nadfriptv.core.database.entity.SyncKey

/**
 * Write operations a sync needs on a catalogue table. Lists of ids must hold at most
 * [MAX_SQL_VARIABLES] items: old Android versions refuse more variables in one statement.
 */
interface CatalogTableDao<E> {
    suspend fun syncKeys(playlistId: Long): List<SyncKey>

    suspend fun insertAll(items: List<E>): List<Long>

    suspend fun updateAll(items: List<E>)

    suspend fun deleteByIds(ids: List<Long>)
}

/** The search index of a table, maintained by the sync (see `SearchEntities.kt`). */
interface SearchIndexDao {
    suspend fun addToSearch(ids: List<Long>)

    suspend fun removeFromSearch(ids: List<Long>)

    /** Indexes every row of the playlist at once: used after a first import. */
    suspend fun rebuildSearch(playlistId: Long)
}

/** SQLite before 3.32 (Android 10 and older) accepts 999 variables per statement; keep a margin. */
const val MAX_SQL_VARIABLES = 500
