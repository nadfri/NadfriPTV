package io.github.nadfri.nadfriptv.core.domain.episodes

import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition

/** What the main button of a series sheet plays: « Reprendre S2 · É4 », « Regarder S2 · É5 » or « Regarder ». */
data class SeriesResume(
    val episode: Episode,
    /** Where to resume; null starts the episode from the beginning. */
    val resumeAtMs: Long?,
    /** True when the user has watched part of the series already. */
    val started: Boolean,
)

object SeriesProgress {
    /**
     * The last episode the user played: resumed where they stopped, or the next one once it is
     * watched (the last one of the series again when there is no next). The first episode otherwise.
     */
    fun resume(episodes: List<Episode>, positions: List<PlaybackPosition>): SeriesResume? {
        val ordered = episodes.sortedWith(compareBy({ it.season }, { it.number }, { it.id }))
        val byId = ordered.associateBy { it.id }
        val last = positions.filter { it.contentId in byId }.maxByOrNull { it.updatedAt }
        if (last == null) return ordered.firstOrNull()?.let { SeriesResume(it, null, false) }
        val episode = byId.getValue(last.contentId)
        return if (ResumeRules.isWatched(last)) {
            SeriesResume(ordered.getOrNull(ordered.indexOf(episode) + 1) ?: episode, resumeAtMs = null, started = true)
        } else {
            SeriesResume(episode, ResumeRules.resumeAt(last), started = true)
        }
    }
}
