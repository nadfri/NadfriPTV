package io.github.nadfri.nadfriptv.core.domain.episodes

/**
 * The episode after [current], crossing seasons (last of season 2 → first of season 3, even when
 * season numbers have gaps). Null at the end of the series or when [current] is unknown.
 */
fun <T> nextEpisode(episodes: List<T>, current: EpisodeKey, key: (T) -> EpisodeKey): T? {
    val ordered = episodes.sortedBy(key)
    val index = ordered.indexOfFirst { key(it) == current }
    return if (index < 0) null else ordered.getOrNull(index + 1)
}

/** The episode before [current], crossing seasons the same way. */
fun <T> previousEpisode(episodes: List<T>, current: EpisodeKey, key: (T) -> EpisodeKey): T? {
    val ordered = episodes.sortedBy(key)
    val index = ordered.indexOfFirst { key(it) == current }
    return if (index <= 0) null else ordered[index - 1]
}
