package io.github.nadfri.nadfriptv.core.model

/** A film or a series: what the Films and Séries grids show, never a live channel. */
enum class TitleKind(val contentType: ContentType) {
    MOVIE(ContentType.MOVIE),
    SERIES(ContentType.SERIES),
}
