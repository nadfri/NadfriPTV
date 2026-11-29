package io.github.nadfri.nadfriptv.core.network.xtream

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlin.io.encoding.Base64

// Reading the loosely typed values of Xtream answers.

private const val MILLIS_PER_SECOND = 1_000L
private val yearPattern = Regex("""\b(19|20)\d{2}\b""")

/** Unix seconds (as text) to epoch milliseconds; 0 or garbage means "unknown". */
internal fun String?.toEpochMillis(): Long? = this?.toLongOrNull()?.takeIf { it > 0 }?.times(MILLIS_PER_SECOND)

internal fun String?.toRating(): Float? = this?.replace(',', '.')?.toFloatOrNull()?.takeIf { it > 0f }

internal fun String?.toYear(): Int? = this?.let { yearPattern.find(it)?.value?.toInt() }

internal fun String?.decodeBase64OrRaw(): String? {
    if (this == null) return null
    return runCatching { Base64.decode(this).decodeToString() }.getOrDefault(this)
}

/** Every episode object of a `get_series_info` answer, with the season number its key gives, if any. */
internal fun episodeObjects(episodes: Any?): List<Pair<Int?, JsonObject>> =
    when (episodes) {
        is JsonObject -> episodes.flatMap { (season, list) -> objectsIn(list).map { season.toIntOrNull() to it } }
        is JsonArray -> episodes.flatMap { item -> objectsIn(item).map { null to it } }
        else -> emptyList()
    }

private fun objectsIn(element: Any?): List<JsonObject> =
    when (element) {
        is JsonObject -> listOf(element)
        is JsonArray -> element.flatMap(::objectsIn)
        else -> emptyList()
    }
