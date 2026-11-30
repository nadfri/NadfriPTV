package io.github.nadfri.nadfriptv.core.domain.guide

import io.github.nadfri.nadfriptv.core.model.EpgProgram

/**
 * The time span the guide grid shows (SPEC-UX screen 05: the only horizontal movement allowed,
 * ◀ ▶ in time). It starts on a half hour, half an hour before now, and moves by half hours.
 */
data class GuideWindow(val start: Long, val end: Long) {
    val span: Long get() = end - start

    fun shifted(steps: Int): GuideWindow = GuideWindow(start + steps * STEP_MS, end + steps * STEP_MS)

    /** Half-hour marks inside the window, for the time ruler. */
    val ticks: List<Long> get() = generateSequence(start) { it + STEP_MS }.takeWhile { it < end }.toList()

    /** Where a programme sits in the window, as fractions of its width; null when it is outside. */
    fun placement(program: EpgProgram): Placement? {
        if (program.endAt <= start || program.startAt >= end) return null
        val left = (maxOf(program.startAt, start) - start).toFloat() / span
        val right = (minOf(program.endAt, end) - start).toFloat() / span
        return Placement(left, right - left)
    }

    /** Fraction of the width where the « now » line goes; null when now is outside the window. */
    fun nowLine(now: Long): Float? = if (now in start until end) (now - start).toFloat() / span else null

    data class Placement(val left: Float, val width: Float)

    companion object {
        const val STEP_MS = 30 * 60 * 1000L
        const val DEFAULT_SPAN_MS = 5 * STEP_MS

        fun around(now: Long, span: Long = DEFAULT_SPAN_MS): GuideWindow {
            val start = now - Math.floorMod(now, STEP_MS) - STEP_MS
            return GuideWindow(start, start + span)
        }
    }
}
