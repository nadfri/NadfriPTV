package io.github.nadfri.nadfriptv.core.common

/** Current time in epoch milliseconds, injected so tests choose the time. */
fun interface Clock {
    fun now(): Long
}
