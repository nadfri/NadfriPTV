package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope

/** ◀ presses from any poster of a grid to the open rail: up to 5 columns, the categories, the rail. */
private const val RAIL_PRESSES = 7

/**
 * From a grid screen, ▶ then ▼ [stepsDown] times then OK: waits for the sheet (its « Retour » button on movies
 * and series). The focus may land on the categories when the grid is not loaded yet: ▶ reaches the
 * grid either way.
 */
fun MacrobenchmarkScope.openSheet(stepsDown: Int) {
    device.waitForIdle()
    device.pressDPadRight()
    device.waitForIdle()
    repeat(stepsDown) {
        device.pressDPadDown()
        device.waitForIdle()
    }
    device.pressDPadCenter()
    waitForText("Retour")
}

/**
 * From the grid of Films or Séries: ◀ to the category column, then [count] times ▼ and OK, as a viewer
 * looks through the categories; ▶ goes back to the grid.
 */
fun MacrobenchmarkScope.changeCategories(count: Int) {
    device.waitForIdle()
    device.pressDPadLeft()
    device.waitForIdle()
    repeat(count) {
        device.pressDPadDown()
        device.pressDPadCenter()
        device.waitForIdle()
    }
    device.pressDPadRight()
    device.waitForIdle()
}

/**
 * Back from a sheet lands on its card in the grid: ◀ until the rail opens on the current tab (from the
 * grid, the categories come first), then ▲ or ▼ to another one, then OK.
 */
fun MacrobenchmarkScope.pickInRail(steps: Int) {
    device.waitForIdle()
    repeat(RAIL_PRESSES) {
        device.pressDPadLeft()
        device.waitForIdle()
    }
    repeat(kotlin.math.abs(steps)) { if (steps < 0) device.pressDPadUp() else device.pressDPadDown() }
    device.pressDPadCenter()
    device.waitForIdle()
}

/** On Home: [rows] times ▼ to the next row, then ▶ [steps] times along it, as a viewer looks for something to watch. */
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
