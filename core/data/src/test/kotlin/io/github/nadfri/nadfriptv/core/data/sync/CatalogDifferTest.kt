package io.github.nadfri.nadfriptv.core.data.sync

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.database.entity.SyncKey
import org.junit.Test

class CatalogDifferTest {
    private data class Item(val id: String, val name: String)

    private fun CatalogDiffer.split(vararg items: Item) = split(items.toList(), Item::id) { it.hashCode() }

    @Test
    fun `sorts a batch into new, changed and unchanged items`() {
        val kept = Item("1", "Kept")
        val differ = CatalogDiffer(listOf(SyncKey(10, "1", kept.hashCode()), SyncKey(11, "2", 0)))

        val diff = differ.split(kept, Item("2", "Changed"), Item("3", "New"))

        assertThat(diff.inserts).containsExactly(Item("3", "New"))
        assertThat(diff.updates).containsExactly(11L to Item("2", "Changed"))
        assertThat(diff.unchanged).isEqualTo(1)
        assertThat(differ.isFirstImport).isFalse()
    }

    @Test
    fun `ignores duplicates of the feed, even across batches`() {
        val differ = CatalogDiffer(emptyList())

        val first = differ.split(Item("1", "A"), Item("1", "A again"))
        val second = differ.split(Item("1", "A later"))

        assertThat(first.inserts).containsExactly(Item("1", "A"))
        assertThat(second.inserts).isEmpty()
        assertThat(differ.isFirstImport).isTrue()
    }

    @Test
    fun `rows the source no longer sends are removed`() {
        val differ = CatalogDiffer(listOf(SyncKey(10, "1", 0), SyncKey(11, "2", 0)))

        differ.split(Item("2", "B"))

        assertThat(differ.removedIds()).containsExactly(10L)
    }

    @Test
    fun `gives the id of existing and freshly inserted rows`() {
        val differ = CatalogDiffer(listOf(SyncKey(10, "1", 0)))
        differ.split(Item("1", "A"), Item("2", "B"))

        differ.recordInserted(listOf("2"), listOf(42))

        assertThat(differ.idOf("1")).isEqualTo(10)
        assertThat(differ.idOf("2")).isEqualTo(42)
        assertThat(differ.idOf("3")).isNull()
    }
}
