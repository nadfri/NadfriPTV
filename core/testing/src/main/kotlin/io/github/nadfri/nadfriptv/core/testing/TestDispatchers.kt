package io.github.nadfri.nadfriptv.core.testing

import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler

/** Dispatchers bound to the test scheduler, so `runTest` controls every coroutine. */
fun testDispatchers(scheduler: TestCoroutineScheduler): AppDispatchers {
    val dispatcher = StandardTestDispatcher(scheduler)
    return AppDispatchers(io = dispatcher, default = dispatcher)
}
