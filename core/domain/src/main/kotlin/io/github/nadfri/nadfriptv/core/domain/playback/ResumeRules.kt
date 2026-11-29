package io.github.nadfri.nadfriptv.core.domain.playback

import io.github.nadfri.nadfriptv.core.model.PlaybackPosition

/** When to offer to resume, and when a content counts as watched (SPEC-UX § 5). */
object ResumeRules {
    /** Under 30 s, the user barely started: play from the beginning, no resume window. */
    const val MIN_RESUME_MS = 30_000L

    /** At 95 % the credits are rolling: the content is watched. */
    const val WATCHED_RATIO = 0.95

    fun isWatched(position: PlaybackPosition): Boolean =
        position.durationMs > 0 && position.positionMs >= position.durationMs * WATCHED_RATIO

    /** Where to offer to resume, or null to start from the beginning. */
    fun resumeAt(position: PlaybackPosition?): Long? =
        position?.takeIf { it.positionMs >= MIN_RESUME_MS && !isWatched(it) }?.positionMs

    /** Fill of the progress bar under a poster (0–1), or null when there is nothing to show. */
    fun progress(position: PlaybackPosition?): Float? {
        if (resumeAt(position) == null || position == null || position.durationMs <= 0) return null
        return (position.positionMs.toFloat() / position.durationMs).coerceIn(0f, 1f)
    }
}

/** Timings of the built-in player (SPEC-UX § 5), shared so screens and tests agree. */
object PlayerTimings {
    /** Controls hide after 5 s without a key press. */
    const val CONTROLS_HIDE_MS = 5_000L

    /** The resume window starts playback on its own after 6 s. */
    const val RESUME_AUTOSTART_MS = 6_000L

    /** The next-episode card counts down 10 s. */
    const val NEXT_EPISODE_COUNTDOWN_MS = 10_000L

    /** Skip buttons jump 30 s. */
    const val SEEK_STEP_MS = 30_000L
}
