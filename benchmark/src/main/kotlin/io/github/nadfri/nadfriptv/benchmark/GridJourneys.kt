package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope

/**
 * From a grid screen, ▶ until a poster showing [poster] has the focus (it may land on the categories when
 * the grid is not loaded yet), then ▼ [stepsDown] times and OK: waits for the sheet (its « Retour » button on
 * movies and series). Each press is checked against the focus.
 */
fun MacrobenchmarkScope.openSheet(
    poster: String,
    stepsDown: Int,
) {
    pressUntilFocused(focusedText(poster), poster) { device.pressDPadRight() }
    repeat(stepsDown) { pressAndAwaitMove { device.pressDPadDown() } }
    device.pressDPadCenter()
    waitForText("Retour")
}

/**
 * From the grid of Films or Séries: ◀ to the category column, then [count] times ▼ and OK, as a viewer
 * looks through the categories; ▶ goes back to the grid. Each ▼ is awaited until the focus has moved.
 */
fun MacrobenchmarkScope.changeCategories(count: Int) {
    pressAndAwaitMove { device.pressDPadLeft() }
    repeat(count) {
        pressAndAwaitMove { device.pressDPadDown() }
        device.pressDPadCenter()
        device.waitForIdle()
    }
    pressAndAwaitMove { device.pressDPadRight() }
}

/**
 * On Home: [rows] times ▼ to the next row, then ▶ [steps] times along it, as a viewer looks for something to
 * watch. Plain presses: the focused card stays in place while its row scrolls, so a move cannot be told
 * from the focus, and nothing is checked after this.
 */
fun MacrobenchmarkScope.browseHomeRows(
    rows: Int,
    steps: Int,
) {
    repeat(rows) {
        device.pressDPadDown()
        device.waitForIdle()
        repeat(steps) {
            device.pressDPadRight()
            device.waitForIdle()
        }
    }
}
