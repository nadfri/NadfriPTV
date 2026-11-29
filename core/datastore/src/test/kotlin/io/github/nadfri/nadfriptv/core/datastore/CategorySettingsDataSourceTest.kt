package io.github.nadfri.nadfriptv.core.datastore

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** SPEC-UX § 8: the arrangement of categories is persisted, per playlist and per type. */
class CategorySettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val arranged =
        CategorySettings(order = listOf("b", "a"), renamed = mapOf("a" to "Sport"), hidden = setOf("c"))

    @Test
    fun `spec 8 - Live, Movies and Series are arranged separately`() =
        runTest {
            val source = CategorySettingsDataSource(folder.preferencesStore(backgroundScope, "categories"))

            source.update(1, ContentType.LIVE) { arranged }

            assertThat(source.settings(1, ContentType.LIVE).first()).isEqualTo(arranged)
            assertThat(source.settings(1, ContentType.MOVIE).first()).isEqualTo(CategorySettings())
            assertThat(source.settings(2, ContentType.LIVE).first()).isEqualTo(CategorySettings())
        }

    @Test
    fun `removing a playlist forgets its arrangement`() =
        runTest {
            val source = CategorySettingsDataSource(folder.preferencesStore(backgroundScope, "categories"))
            source.update(1, ContentType.SERIES) { arranged }

            source.clearPlaylist(1)

            assertThat(source.settings(1, ContentType.SERIES).first()).isEqualTo(CategorySettings())
        }

    @Test
    fun `a corrupted entry falls back to the provider's arrangement`() =
        runTest {
            val store = folder.preferencesStore(backgroundScope, "categories")
            store.edit { it[stringPreferencesKey("categories_1_LIVE")] = "{not json" }

            assertThat(CategorySettingsDataSource(store).settings(1, ContentType.LIVE).first())
                .isEqualTo(CategorySettings())
        }
}
