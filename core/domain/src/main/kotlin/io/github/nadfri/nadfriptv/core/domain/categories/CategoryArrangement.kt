package io.github.nadfri.nadfriptv.core.domain.categories

import io.github.nadfri.nadfriptv.core.model.CategorySettings

/** A category as screens show it, after the user's renaming, hiding and ordering. */
data class ArrangedCategory<T>(val item: T, val key: String, val displayName: String, val hidden: Boolean)

/** Applies and edits [CategorySettings] (SPEC-UX § 8: rename, hide, reorder). */
object CategoryArrangement {
    /**
     * Categories in the user's order; those never moved keep the provider's order, after the moved ones.
     * Hidden categories are dropped unless [includeHidden] (the settings screen lists them all).
     */
    fun <T> arrange(
        items: List<T>,
        settings: CategorySettings,
        key: (T) -> String,
        name: (T) -> String,
        includeHidden: Boolean = false,
    ): List<ArrangedCategory<T>> {
        val rank = settings.order.withIndex().associate { (index, k) -> k to index }
        return items
            .withIndex()
            .sortedWith(compareBy({ rank[key(it.value)] ?: Int.MAX_VALUE }, { it.index }))
            .map { (_, item) ->
                val k = key(item)
                ArrangedCategory(item, k, settings.renamed[k] ?: name(item), hidden = k in settings.hidden)
            }.filter { includeHidden || !it.hidden }
    }

    /** A blank name gives the category back its provider name. */
    fun rename(settings: CategorySettings, key: String, name: String): CategorySettings {
        val trimmed = name.trim()
        val renamed = if (trimmed.isEmpty()) settings.renamed - key else settings.renamed + (key to trimmed)
        return settings.copy(renamed = renamed)
    }

    fun setHidden(settings: CategorySettings, key: String, hidden: Boolean): CategorySettings =
        settings.copy(hidden = if (hidden) settings.hidden + key else settings.hidden - key)

    /**
     * Moves [key] by [offset] places (−1 = up) within [displayedKeys], the full list as the settings
     * screen shows it. The whole list becomes the stored order, so the move survives later syncs.
     */
    fun move(settings: CategorySettings, displayedKeys: List<String>, key: String, offset: Int): CategorySettings {
        val from = displayedKeys.indexOf(key)
        if (from < 0) return settings
        val to = (from + offset).coerceIn(0, displayedKeys.lastIndex)
        val order = displayedKeys.toMutableList().apply { add(to, removeAt(from)) }
        return settings.copy(order = order)
    }
}
