package io.github.nadfri.nadfriptv.core.common

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Dispatchers handed to every class that does disk or network work. Never write `Dispatchers.IO`
 * directly: tests pass a test dispatcher here and stay deterministic.
 */
class AppDispatchers(val io: CoroutineDispatcher, val default: CoroutineDispatcher)
