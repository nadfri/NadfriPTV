package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code run at start-up and on the main screens, so it ships compiled ahead of time.
 * Run: ANDROID_SERIAL=emulator-5554 ./gradlew :app:generateBaselineProfile (see docs/PLAN.md).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() =
        rule.collect(packageName = APP_PACKAGE, includeInStartupProfile = true) {
            startOnHome()
            openLive()
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            openGuideFromLive()
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            device.pressDPadRight()
            device.waitForIdle()
        }

    private companion object {
        const val SCROLL_STEPS = 15
    }
}
