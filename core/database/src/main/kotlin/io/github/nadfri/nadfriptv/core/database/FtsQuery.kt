package io.github.nadfri.nadfriptv.core.database

/**
 * Turns what the user typed into a safe FTS4 expression: each word becomes a prefix search
 * (`tele fr` → `tele* fr*`) and FTS operators or quotes are dropped, so no input can break the query.
 */
object FtsQuery {
    private val nonWord = Regex("""[^\p{L}\p{N}]+""")

    /** The expression, or null when there is nothing to search. */
    fun from(text: String): String? =
        text
            .split(nonWord)
            .filter { it.isNotEmpty() }
            .joinToString(" ") { "$it*" }
            .ifEmpty { null }
}
