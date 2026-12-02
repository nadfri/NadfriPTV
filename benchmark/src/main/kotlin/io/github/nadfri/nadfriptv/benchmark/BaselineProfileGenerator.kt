package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code run at start-up and on the main screens (Home and its rows, Films, Séries and their sheets,
 * TV en direct, Guide TV), so it ships compiled ahead of time. Needs Android 13+ (API 33) or a
 * rooted device; see docs/PLAN.md for the command.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() =
        rule.collect(
            packageName = APP_PACKAGE,
            // Up to 15 runs by default (≈ 14 min on the emulator):
            // 2 identical profiles in a row are enough.
            maxIterations = MAX_RUNS,
            stableIterations = STABLE_RUNS,
            includeInStartupProfile = true,
        ) {
            startOnHome()
            // Films, a few of its categories and down its grid, a movie sheet, then the same in Séries:
            // back from a sheet opens the rail. Without the category changes, building a new grid ran
            // partly uncompiled.
            openMovies()
            changeCategories(CATEGORY_CHANGES)
            // Down the grid: Paging loads more pages and new rows of posters are built.
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            openSheet(stepsDown = 2)
            repeat(SHEET_STEPS) { device.pressDPadDown() }
            device.pressBack()
            pickInRail(1)
            waitForText("Séries 0")
            changeCategories(CATEGORY_CHANGES)
            // Down the grid: Paging loads more pages and new rows of posters are built.
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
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
            // Home again and its rows, last: each new row is built while the list scrolls to it.
            startOnHome()
            browseHomeRows(HOME_ROWS, HOME_STEPS)
        }

    private companion object {
        const val SCROLL_STEPS = 15
        const val MAX_RUNS = 4
        const val STABLE_RUNS = 2
        const val SHEET_STEPS = 3
        const val CATEGORY_CHANGES = 4
        const val HOME_ROWS = 6
        const val HOME_STEPS = 6

        // TV en direct is three tabs above Séries in the rail.
        const val SERIES_TO_LIVE = -3
    }
}
