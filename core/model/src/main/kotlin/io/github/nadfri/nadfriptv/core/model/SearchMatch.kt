package io.github.nadfri.nadfriptv.core.model

/** The tabs of the search page, in their order on screen: everything, then one kind of content each. */
enum class SearchTab { ALL, CHANNELS, MOVIES, SERIES }

/** What a search result is: a live channel, a film or a series. */
enum class SearchKind(val contentType: ContentType) {
    CHANNEL(ContentType.LIVE),
    MOVIE(ContentType.MOVIE),
    SERIES(ContentType.SERIES),
    ;

    companion object {
        fun of(type: ContentType): SearchKind = entries.first { it.contentType == type }
    }
}

/**
 * A title whose name matches what was typed, with only what the result grid needs: its card, its
 * category (for the language and the quality filters) and its rating (for the order).
 */
data class SearchMatch(
    val kind: SearchKind,
    val id: Long,
    val name: String,
    /** The poster of a film or series, the logo of a channel. */
    val imageUrl: String?,
    val rating: Float?,
    val year: Int?,
    val categoryRemoteId: String?,
)
