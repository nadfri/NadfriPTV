package io.github.nadfri.nadfriptv.core.domain.quality

import io.github.nadfri.nadfriptv.core.model.Quality

/** One entry shown to the user, standing for every quality variant of the same channel or category. */
data class VariantGroup<T>(
    val key: String,
    val displayName: String,
    /** Variants in the provider's order, each with the quality its name announces. */
    val variants: List<Pair<T, Quality?>>,
) {
    /** The preferred quality if a variant has it, otherwise the best one available (SPEC-UX § 8). */
    fun pick(preferred: Quality): T =
        variants.firstOrNull { it.second == preferred }?.first
            ?: variants.maxBy { it.second.rank() }.first

    val qualities: List<Quality> get() = variants.mapNotNull { it.second }.distinct().sorted()
}

/** A name without marker is ranked like HD: what most providers send by default. */
private fun Quality?.rank() = (this ?: Quality.HD).ordinal

/**
 * Merges the quality variants of a list ("TF1 SD", "TF1 HD", "TF1 4K" → "TF1"), keeping the order
 * in which each group first appears.
 */
fun <T> groupQualityVariants(items: List<T>, name: (T) -> String): List<VariantGroup<T>> {
    val groups = LinkedHashMap<String, MutableList<Pair<T, ParsedName>>>()
    for (item in items) {
        val parsed = NameParser.parse(name(item))
        groups.getOrPut(parsed.groupKey) { mutableListOf() } += item to parsed
    }
    return groups.map { (key, members) ->
        VariantGroup(
            key = key,
            displayName = members.minBy { it.second.displayName.length }.second.displayName,
            variants = members.map { (item, parsed) -> item to parsed.quality },
        )
    }
}
