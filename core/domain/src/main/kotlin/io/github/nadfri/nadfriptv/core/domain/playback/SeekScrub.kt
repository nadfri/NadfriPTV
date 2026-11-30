package io.github.nadfri.nadfriptv.core.domain.playback

/**
 * Moving the cursor of the progress bar with ◀ ▶ (SPEC-UX § 5): small steps for a tap, bigger ones
 * the longer the key is held, so the end of a two-hour film is a few seconds away.
 */
object SeekScrub {
    const val TAP_STEP_MS = 10_000L
    const val HELD_STEP_MS = 30_000L
    const val LONG_HELD_STEP_MS = 60_000L

    /** Key repeats (about 20 a second) before the step grows. */
    const val HELD_AFTER = 15
    const val LONG_HELD_AFTER = 40

    fun step(repeatCount: Int): Long =
        when {
            repeatCount < HELD_AFTER -> TAP_STEP_MS
            repeatCount < LONG_HELD_AFTER -> HELD_STEP_MS
            else -> LONG_HELD_STEP_MS
        }

    /** Where the cursor goes from [fromMs], one step [forward] or back, never past the start or the end. */
    fun move(
        fromMs: Long,
        forward: Boolean,
        repeatCount: Int,
        durationMs: Long,
    ): Long {
        val step = step(repeatCount)
        return (if (forward) fromMs + step else fromMs - step).coerceIn(0, durationMs.coerceAtLeast(0))
    }
}
