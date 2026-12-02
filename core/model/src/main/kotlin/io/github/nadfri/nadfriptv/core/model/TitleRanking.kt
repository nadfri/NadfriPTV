package io.github.nadfri.nadfriptv.core.model

/** A list of every film or series of a playlist, whatever its category (« Voir tout » on Home). */
enum class TitleRanking {
    /** Latest added films, latest updated series first. */
    NEWEST,

    /** Best rated first; titles without a rating are left out. */
    TOP_RATED,
}
