package io.github.nadfri.nadfriptv.core.model

/**
 * How the user arranged the categories of one playlist and one content type (SPEC-UX § 8):
 * Live, Movies and Series are arranged separately. Categories are identified by their group key
 * (quality variants merged), which stays the same from one sync to the next.
 */
data class CategorySettings(
    /** Keys in the order chosen by the user; categories not listed come after, in the provider's order. */
    val order: List<String> = emptyList(),
    val renamed: Map<String, String> = emptyMap(),
    val hidden: Set<String> = emptySet(),
)
