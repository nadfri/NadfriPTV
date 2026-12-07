package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.database.TransactionRunner
import io.github.nadfri.nadfriptv.core.database.dao.CatalogTableDao
import io.github.nadfri.nadfriptv.core.database.dao.MAX_SQL_VARIABLES
import io.github.nadfri.nadfriptv.core.database.dao.SearchIndexDao

/**
 * Writes one table during a sync: each batch in its own transaction (the UI keeps reading the
 * previous rows meanwhile), removals only once the whole source was read successfully.
 * [R] is the item sent by the source; its `hashCode()` (a data class) is the content hash.
 */
internal class TableSync<R : Any, E>(
    private val playlistId: Long,
    private val dao: CatalogTableDao<E>,
    private val search: SearchIndexDao?,
    private val transactions: TransactionRunner,
    private val remoteId: (R) -> String,
    /** Builds the row; id 0 for a new one. */
    private val toEntity: (item: R, id: Long) -> E,
    /** Told the ids of the rows added, in the same transaction (« Nouveau » on films and series). */
    private val onInserted: suspend (ids: List<Long>) -> Unit = {},
) {
    private lateinit var differ: CatalogDiffer
    private var counts = SyncCounts()

    suspend fun start() {
        differ = CatalogDiffer(dao.syncKeys(playlistId))
    }

    fun idOf(remoteId: String): Long? = differ.idOf(remoteId)

    suspend fun write(batch: List<R>) {
        val diff = differ.split(batch, remoteId) { it.hashCode() }
        if (diff.inserts.isEmpty() && diff.updates.isEmpty()) {
            counts += SyncCounts(unchanged = diff.unchanged)
            return
        }
        transactions.inTransaction {
            val newIds = dao.insertAll(diff.inserts.map { toEntity(it, 0) })
            differ.recordInserted(diff.inserts.map(remoteId), newIds)
            if (newIds.isNotEmpty()) onInserted(newIds)
            dao.updateAll(diff.updates.map { (id, item) -> toEntity(item, id) })
            val updatedIds = diff.updates.map { it.first }
            if (search != null && !differ.isFirstImport) {
                updatedIds.chunked(MAX_SQL_VARIABLES).forEach { search.removeFromSearch(it) }
                (newIds + updatedIds).chunked(MAX_SQL_VARIABLES).forEach { search.addToSearch(it) }
            }
        }
        counts += SyncCounts(added = diff.inserts.size, updated = diff.updates.size, unchanged = diff.unchanged)
    }

    /** Deletes what the source no longer has and, after a first import, builds the search index. */
    suspend fun finish(): SyncCounts {
        val removed = differ.removedIds()
        transactions.inTransaction {
            removed.chunked(MAX_SQL_VARIABLES).forEach { ids ->
                search?.removeFromSearch(ids)
                dao.deleteByIds(ids)
            }
            if (search != null && differ.isFirstImport) search.rebuildSearch(playlistId)
        }
        counts += SyncCounts(removed = removed.size)
        return counts
    }
}
