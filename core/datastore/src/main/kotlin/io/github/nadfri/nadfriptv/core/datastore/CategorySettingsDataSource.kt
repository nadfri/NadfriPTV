package io.github.nadfri.nadfriptv.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Renamed, hidden and reordered categories, one JSON entry per playlist and content type.
 * A corrupted entry falls back to the provider's arrangement instead of crashing.
 */
class CategorySettingsDataSource(private val dataStore: DataStore<Preferences>) {
    fun settings(playlistId: Long, type: ContentType): Flow<CategorySettings> {
        val key = keyOf(playlistId, type)
        return dataStore.data.map { decode(it[key]) }.distinctUntilChanged()
    }

    suspend fun update(playlistId: Long, type: ContentType, transform: (CategorySettings) -> CategorySettings) {
        val key = keyOf(playlistId, type)
        dataStore.edit { stored ->
            val updated = transform(decode(stored[key]))
            if (updated == CategorySettings()) stored.remove(key) else stored[key] = encode(updated)
        }
    }

    /** Forgets everything about a removed playlist. */
    suspend fun clearPlaylist(playlistId: Long) {
        dataStore.edit { stored -> ContentType.entries.forEach { stored.remove(keyOf(playlistId, it)) } }
    }

    private fun keyOf(playlistId: Long, type: ContentType) =
        stringPreferencesKey(
            "categories_${playlistId}_${type.name}",
        )

    private fun encode(settings: CategorySettings) =
        json.encodeToString(StoredCategorySettings(settings.order, settings.renamed, settings.hidden.toList()))

    private fun decode(raw: String?): CategorySettings {
        val stored =
            try {
                raw?.let { json.decodeFromString<StoredCategorySettings>(it) }
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } ?: return CategorySettings()
        return CategorySettings(stored.order, stored.renamed, stored.hidden.toSet())
    }

    @Serializable
    private data class StoredCategorySettings(
        val order: List<String> = emptyList(),
        val renamed: Map<String, String> = emptyMap(),
        val hidden: List<String> = emptyList(),
    )

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
