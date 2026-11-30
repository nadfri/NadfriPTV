package io.github.nadfri.nadfriptv.core.domain.playback

/**
 * The « Épisode suivant dans 10 s » card (SPEC-UX § 5). Providers give no credits marker, so the
 * card shows for the last 10 s of the episode and counts the time left: pausing pauses it too.
 */
object NextUp {
    private const val MS_PER_SECOND = 1_000L

    /** Seconds shown on the card, or null when it is not time yet (or the duration is unknown). */
    fun secondsLeft(
        positionMs: Long,
        durationMs: Long,
        countdownMs: Long = PlayerTimings.NEXT_EPISODE_COUNTDOWN_MS,
    ): Int? {
        val remaining = (durationMs - positionMs).coerceAtLeast(0)
        return if (durationMs <= countdownMs || remaining > countdownMs) {
            null
        } else {
            ((remaining + MS_PER_SECOND - 1) / MS_PER_SECOND).toInt()
        }
    }
}
