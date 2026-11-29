package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.database.entity.SyncKey

/** What one batch changes: rows to insert, and rows to update with their existing id. */
internal data class BatchDiff<T>(val inserts: List<T>, val updates: List<Pair<Long, T>>, val unchanged: Int)

/**
 * Compares what a source sends with what the table already holds, batch after batch, to write only
 * the differences. Keeps one small key per existing row (id, provider id, content hash).
 */
internal class CatalogDiffer(existing: List<SyncKey>) {
    private val known = HashMap<String, SyncKey>(existing.size * 2).apply { existing.forEach { put(it.remoteId, it) } }
    private val inserted = HashMap<String, Long>()
    private val seen = HashSet<String>(existing.size * 2)

    /** True when the table had nothing for this playlist: the search index is built once at the end. */
    val isFirstImport = existing.isEmpty()

    /** Splits [batch]; an item already seen in this sync (duplicate in the feed) is ignored. */
    fun <T> split(batch: List<T>, remoteId: (T) -> String, hash: (T) -> Int): BatchDiff<T> {
        val inserts = ArrayList<T>()
        val updates = ArrayList<Pair<Long, T>>()
        var unchanged = 0
        for (item in batch) {
            val id = remoteId(item)
            if (!seen.add(id)) continue
            val current = known[id]
            when {
                current == null -> inserts += item
                current.contentHash != hash(item) -> updates += current.id to item
                else -> unchanged++
            }
        }
        return BatchDiff(inserts, updates, unchanged)
    }

    /** Remembers the ids the database gave to inserted rows. */
    fun recordInserted(remoteIds: List<String>, ids: List<Long>) {
        remoteIds.forEachIndexed { index, remoteId -> inserted[remoteId] = ids[index] }
    }

    /** Row id of an item seen in this sync, existing or just inserted. */
    fun idOf(remoteId: String): Long? = known[remoteId]?.id ?: inserted[remoteId]

    /** Rows the source no longer sends. Only valid once the whole source was read. */
    fun removedIds(): List<Long> = known.values.filter { it.remoteId !in seen }.map { it.id }
}
