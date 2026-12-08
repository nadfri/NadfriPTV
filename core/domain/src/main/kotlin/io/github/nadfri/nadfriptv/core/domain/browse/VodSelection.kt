package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * The category column of Films or Séries and the chosen category: every provider category on its own, the user's
 * arrangement applied (SPEC-UX § 8), like the live categories.
 */
data class VodSelection(
    val categories: List<BrowseCategory> = emptyList(),
    val selected: BrowseCategory? = null,
) {
    /** The provider sent no category: the playlist has no title of this kind at all. */
    val catalogEmpty: Boolean get() = categories.all { it in BuiltIn }

    companion object {
        val Newest = BrowseCategory(key = "@newest", name = "", remoteIds = emptyList())
        private val BuiltIn = listOf(BrowseCategory.Favorites, BrowseCategory.Recent, Newest)

        /** [selectedKey], or Nouveautés when it is null or gone. */
        fun of(
            categories: Flow<List<Category>>,
            settings: Flow<CategorySettings>,
            selectedKey: Flow<String?>,
        ): Flow<VodSelection> =
            combine(categories, settings, selectedKey) { all, arrangement, key ->
                val provider = LiveBrowsing.categories(all, arrangement)
                val shown = BuiltIn + provider
                VodSelection(shown, shown.firstOrNull { it.key == key } ?: Newest)
            }.distinctUntilChanged()
    }
}
