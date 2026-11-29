package io.github.nadfri.nadfriptv.core.network.m3u

internal data class ExtInf(val title: String, val attributes: Map<String, String>)

/**
 * Reads `#EXTINF:-1 tvg-id="x" group-title="News, FR",Display name`. Tolerates missing attributes,
 * single or double quotes, unquoted values, commas inside quotes and a missing title.
 */
internal object ExtInfParser {
    fun parse(line: String): ExtInf {
        val attributes = HashMap<String, String>(INITIAL_CAPACITY)
        var index = line.indexOf(':') + 1
        // Skip the duration (-1, 0, 123.4).
        while (index < line.length && !line[index].isWhitespace() && line[index] != ',') index++
        while (index < line.length) {
            val char = line[index]
            when {
                char.isWhitespace() -> index++
                char == ',' -> return ExtInf(titleAfter(line, index, attributes), attributes)
                else -> index = readAttribute(line, index, attributes)
            }
        }
        return ExtInf(attributes["tvg-name"].orEmpty(), attributes)
    }

    /** The title after the comma, or `tvg-name` when the title is empty. */
    private fun titleAfter(line: String, comma: Int, attributes: Map<String, String>) =
        line.substring(comma + 1).trim().ifEmpty { attributes["tvg-name"].orEmpty() }

    /** Reads `key=value` from [start] into [into]; returns the index right after it. */
    private fun readAttribute(line: String, start: Int, into: MutableMap<String, String>): Int {
        val keyEnd = line.indexOfFirstFrom(start) { it == '=' || it.isTokenEnd() }
        if (keyEnd >= line.length || line[keyEnd] != '=') return keyEnd
        val key = line.substring(start, keyEnd).lowercase()
        return readValue(line, keyEnd + 1) { into[key] = it }
    }

    /** Reads a quoted or bare value from [start]; returns the index right after it. */
    private inline fun readValue(line: String, start: Int, store: (String) -> Unit): Int {
        val quote = line.getOrNull(start)?.takeIf { it == '"' || it == '\'' }
        val end =
            if (quote != null) {
                line.indexOf(quote, startIndex = start + 1).takeIf { it >= 0 } ?: line.length
            } else {
                line.indexOfFirstFrom(start) { it.isTokenEnd() }
            }
        store(if (quote != null) line.substring(start + 1, end).trim() else line.substring(start, end))
        return if (quote != null) minOf(end + 1, line.length) else end
    }

    private fun Char.isTokenEnd() = isWhitespace() || this == ','

    /** Index of the first char from [start] matching [predicate], or the length of the string. */
    private inline fun String.indexOfFirstFrom(start: Int, predicate: (Char) -> Boolean): Int {
        var index = start
        while (index < length && !predicate(this[index])) index++
        return index
    }

    private const val INITIAL_CAPACITY = 8
}
