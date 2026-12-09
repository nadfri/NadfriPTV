package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code run at start-up and on the main screens (Home and its rows, Films, Séries and their sheets,
 * TV en direct with its preview and full screen, Guide TV), so it ships compiled ahead of time.
 * Needs Android 13+ (API 33) or a rooted device; see docs/PLAN.md for the command.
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
            visitBuiltInCategories("Films 0", "Film n°")
            changeCategories(CATEGORY_CHANGES)
            // Down the grid: Paging loads more pages and new rows of posters are built.
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            openSheet(stepsDown = 2)
            repeat(SHEET_STEPS) { device.pressDPadDown() }
            device.pressBack()
            pickInRail(1)
            waitForText("Séries 0")
            visitBuiltInCategories("Séries 0", "Série ")
            changeCategories(CATEGORY_CHANGES)
            // Down the grid: Paging loads more pages and new rows of posters are built.
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            openSheet(stepsDown = 2)
            repeat(SHEET_STEPS) { device.pressDPadDown() }
            device.pressBack()
            // Séries → TV en direct, three tabs up, then the guide.
            pickInRail(SERIES_TO_LIVE)
            waitForText("Thème 0")
            previewThenFullScreen()
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            openGuideFromLive()
            repeat(SCROLL_STEPS) { device.pressDPadDown() }
            device.pressDPadRight()
            device.waitForIdle()
            // Home again and its rows, last: each new row is built while the list scrolls to it.
            startOnHome()
            browseHomeRows(HOME_ROWS, HOME_STEPS)
            // The search, last: letters typed one by one, the results, then its two filters.
            searchAndFilter()
        }

    private fun MacrobenchmarkScope.visitBuiltInCategories(provider: String, poster: String) {
        val focusedPoster = By.focused(true).hasDescendant(By.textStartsWith(poster))
        check(device.wait(Until.hasObject(focusedPoster), FOCUS_WAIT_MS)) { "No focused poster in $provider" }
        device.pressDPadLeft()
        // ◀ from the first poster lands on the category in line with it, or back on the current one: where
        // depends on the screen height and the category left open, so ▲ is pressed until Favoris has the
        // focus. « Rechercher » is above it: each new focus is awaited a moment, the tree following it a
        // little late, or a press too many would open the search.
        val focusedFavorites = By.focused(true).hasDescendant(By.textStartsWith("FAVORIS"))
        var ups = 0
        while (!device.wait(Until.hasObject(focusedFavorites), SETTLE_MS)) {
            check(ups++ < MAX_UPS_TO_FAVORITES) { "Favoris never had the focus in $provider" }
            device.pressDPadUp()
        }
        device.pressDPadCenter()
        waitForText("FAVORIS ·")
        for (category in listOf("VUS RÉCEMMENT ·", "NOUVEAUTÉS ·", "$provider ·")) {
            device.pressDPadDown()
            device.pressDPadCenter()
            waitForText(category)
        }
        device.pressDPadRight()
    }

    /**
     * OK on a channel starts its preview in Direct, OK again opens it full screen, ▲ zaps, Back returns to
     * the list. A stream the emulator cannot decode stays a preview: the full screen is skipped then.
     */
    private fun MacrobenchmarkScope.previewThenFullScreen() {
        val focusedChannel = By.focused(true).hasDescendant(By.textStartsWith("Chaîne "))
        device.pressDPadCenter()
        Thread.sleep(PLAY_WAIT_MS)
        device.pressDPadCenter()
        Thread.sleep(PLAY_WAIT_MS)
        if (device.hasObject(focusedChannel)) return
        device.pressDPadUp()
        Thread.sleep(PLAY_WAIT_MS)
        // The first Back may only close the controls the zap brought up.
        repeat(BACKS_TO_LIVE) {
            if (!device.hasObject(focusedChannel)) {
                device.pressBack()
                device.waitForIdle()
            }
        }
        check(device.wait(Until.hasObject(focusedChannel), FOCUS_WAIT_MS)) { "Never back to the channel list" }
    }

    private companion object {
        const val PLAY_WAIT_MS = 3_000L
        const val BACKS_TO_LIVE = 3
        const val SCROLL_STEPS = 15
        const val MAX_RUNS = 4
        const val STABLE_RUNS = 2
        const val SHEET_STEPS = 3
        const val CATEGORY_CHANGES = 4
        const val MAX_UPS_TO_FAVORITES = 50
        const val SETTLE_MS = 1_000L
        const val FOCUS_WAIT_MS = 10_000L
        const val HOME_ROWS = 6
        const val HOME_STEPS = 6

        // TV en direct is three tabs above Séries in the rail.
        const val SERIES_TO_LIVE = -3
    }
}
