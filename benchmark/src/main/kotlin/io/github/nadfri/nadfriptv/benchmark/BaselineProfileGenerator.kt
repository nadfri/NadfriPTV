package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code run at start-up and on the main screens (Home, Films, Séries and their sheets,
 * TV en direct, Guide TV), so it ships compiled ahead of time. Needs Android 13+ (API 33) or a
 * rooted device; see docs/PLAN.md for the command.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() =
        rule.collect(packageName = APP_PACKAGE, includeInStartupProfile = true) {
            startOnHome()
            // Films, a movie sheet, then Séries and a series sheet: back from a sheet opens the rail.
            openMovies()
            openSheet(stepsDown = 2)
            repeat(SHEET_STEPS) { device.pressDPadDown() }
            device.pressBack()
            pickInRail(1)
            waitForText("Séries 0")
            openSheet(stepsDown = 2)
            repeat(SHEET_STEPS) { device.pressDPadDown() }
            device.pressBack()
            // Séries → TV en direct, three tabs up, then the guide.
            pickInRail(SERIES_TO_LIVE)
            waitForText("Thème 0")
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            openGuideFromLive()
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            device.pressDPadRight()
            device.waitForIdle()
        }

    private companion object {
        const val SCROLL_STEPS = 15
        const val SHEET_STEPS = 3

        // TV en direct is three tabs above Séries in the rail.
        const val SERIES_TO_LIVE = -3
    }
}
