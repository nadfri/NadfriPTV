package io.github.nadfri.nadfriptv.core.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Current time in epoch milliseconds, injected so tests choose the time. */
fun interface Clock {
    fun now(): Long
}

/**
 * The time now, then again at each [periodMs] boundary (« 20:46:00 », not 46 s after opening),
 * so progress bars and « now » lines move together. Never ends: collect it from a scope that does.
 */
fun Clock.ticks(periodMs: Long): Flow<Long> =
    flow {
        while (true) {
            val now = now()
            emit(now)
            delay(periodMs - now % periodMs)
        }
    }
