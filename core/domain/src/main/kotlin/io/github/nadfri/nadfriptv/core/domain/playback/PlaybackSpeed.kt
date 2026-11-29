package io.github.nadfri.nadfriptv.core.domain.playback

/** Speeds offered by the player (SPEC-UX § 5: 0.5× to 2×). */
object PlaybackSpeed {
    const val NORMAL = 1f
    val choices = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

    /** The offered speed closest to [value] (a stored value from an older version, a corrupted one…). */
    fun coerce(value: Float?): Float = value?.let { v -> choices.minBy { kotlin.math.abs(it - v) } } ?: NORMAL
}

/**
 * What a remembered speed belongs to: a whole series (every episode plays at the same speed) or one
 * movie. SPEC-UX § 5: the speed is remembered per series and per movie, from one session to the next.
 */
sealed interface SpeedScope {
    val storageKey: String

    data class OfSeries(val seriesId: Long) : SpeedScope {
        override val storageKey get() = "series_$seriesId"
    }

    data class OfMovie(val movieId: Long) : SpeedScope {
        override val storageKey get() = "movie_$movieId"
    }
}
