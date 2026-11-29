package io.github.nadfri.nadfriptv.core.domain.history

import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition

/** « Dernier accès » sorting and the watch history (SPEC-UX § 3: Home, My list). */
object LastAccess {
    /**
     * Most recently opened first; items never opened come after, in their original order
     * (so a fresh install still shows the provider's order).
     */
    fun <T> sortedByLastAccess(items: List<T>, lastAccessedAt: (T) -> Long?): List<T> {
        val (opened, neverOpened) = items.partition { lastAccessedAt(it) != null }
        return opened.sortedByDescending { lastAccessedAt(it) } + neverOpened
    }

    /** One entry per content, the latest first, at most [limit]. */
    fun history(positions: List<PlaybackPosition>, limit: Int): List<PlaybackPosition> =
        positions
            .groupBy { it.contentType to it.contentId }
            .map { (_, sameContent) -> sameContent.maxBy { it.updatedAt } }
            .sortedByDescending { it.updatedAt }
            .take(limit)

    /** The « Reprendre » row: started, not finished, latest first. */
    fun continueWatching(positions: List<PlaybackPosition>, limit: Int): List<PlaybackPosition> =
        history(positions, Int.MAX_VALUE).filter { ResumeRules.resumeAt(it) != null }.take(limit)
}
