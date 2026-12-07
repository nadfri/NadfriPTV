package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * The category column of Films or Séries and the chosen category: quality variants merged, the user's
 * arrangement applied (SPEC-UX § 8), like the live categories.
 */
data class VodSelection(
    val categories: List<MergedCategory> = emptyList(),
    val selected: MergedCategory? = null,
) {
    /** The provider sent no category: the playlist has no title of this kind at all. */
    val catalogEmpty: Boolean get() = categories.all { it in BuiltIn }

    companion object {
        val Newest = MergedCategory(key = "@newest", name = "", remoteIds = emptyList())
        private val BuiltIn = listOf(MergedCategory.Favorites, MergedCategory.Recent, Newest)

        /** [selectedKey], or the first provider category when it is null or gone. */
        fun of(
            categories: Flow<List<Category>>,
            settings: Flow<CategorySettings>,
            selectedKey: Flow<String?>,
        ): Flow<VodSelection> =
            combine(categories, settings, selectedKey) { all, arrangement, key ->
                val merged = LiveBrowsing.categories(all, arrangement)
                val shown = BuiltIn + merged
                VodSelection(shown, shown.firstOrNull { it.key == key } ?: merged.firstOrNull() ?: Newest)
            }.distinctUntilChanged()
    }
}
