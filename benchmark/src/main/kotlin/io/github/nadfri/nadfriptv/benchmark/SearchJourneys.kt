package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Until

private const val FOCUS_WAIT_MS = 10_000L
private const val RESULT_ROWS = 4
private const val MAX_MOVES = 10
private const val MAX_BACKS = 4
private const val SETTLE_MS = 1_500L

/** A letter at a time, as on a remote: each one searches again once the typing pauses. */
private val TYPED = listOf("f", "i", "l", "m")

/** The pause after a letter, longer than the search's (250 ms), so each letter is really searched. */
private const val LETTER_PAUSE_MS = 600L

/**
 * From Home: the magnifier of the rail, a few letters, down the results, then the Langues and Qualité
 * panels opened, one box checked and unchecked in each, and closed. The fake playlist's categories carry
 * no language: its titles are under « Sans langue », kept by default. Each move is checked against the
 * focus, as the keyboard and the screen size change where a press lands.
 */
fun MacrobenchmarkScope.searchAndFilter() {
    openSearchFromRail()
    waitForText("Rechercher une chaîne")
    TYPED.forEach {
        device.executeShellCommand("input text $it")
        Thread.sleep(LETTER_PAUSE_MS)
    }
    waitForText("Films · ")
    hideKeyboard()
    moveUntilFocused("Film n°") { device.pressDPadDown() }
    repeat(RESULT_ROWS) {
        device.pressDPadDown()
        device.waitForIdle()
    }
    moveUntilFocused("Tout · ") { device.pressDPadUp() }
    moveUntilFocused("Langues : ") { device.pressDPadRight() }
    togglePanel("Langues")
    moveUntilFocused("Qualité : ") { device.pressDPadRight() }
    togglePanel("Qualité")
    leaveSearch()
}

/**
 * Back empties the field, then leaves for Home: the next run starts where the others end, as a process
 * left on the search would reopen on it.
 */
private fun MacrobenchmarkScope.leaveSearch() {
    val field = By.textStartsWith("Rechercher une chaîne")
    val tabs = By.textStartsWith("Films · ")
    repeat(MAX_BACKS) {
        if (!device.hasObject(field) && !device.hasObject(tabs)) return@repeat
        device.pressBack()
        device.waitForIdle()
    }
    waitForHome()
}

/**
 * ◀ until the rail has the focus (it opens on the current tab, Home), ▲ to the magnifier, then OK. How
 * many ◀ depends on where the last row left the focus.
 */
private fun MacrobenchmarkScope.openSearchFromRail() {
    moveUntil(By.focused(true).hasDescendant(By.desc("Accueil")), "Accueil") { device.pressDPadLeft() }
    moveUntil(By.focused(true).hasDescendant(By.desc("Recherche")), "Recherche") { device.pressDPadUp() }
    device.pressDPadCenter()
    device.waitForIdle()
}

/** The keyboard opens with the field's focus on a phone: Back closes it (and leaves the text). */
private fun MacrobenchmarkScope.hideKeyboard() {
    device.waitForIdle()
    if ("mInputShown=true" in device.executeShellCommand("dumpsys input_method")) {
        device.pressBack()
        device.waitForIdle()
    }
}

/**
 * Presses [move] until the focused element shows [text]. The tree the remote's presses are checked on
 * follows the focus a little late: after each press the new focus is awaited a moment, or a press too
 * many would go past it.
 */
private fun MacrobenchmarkScope.moveUntilFocused(text: String, move: () -> Unit) =
    moveUntil(By.focused(true).hasDescendant(By.textStartsWith(text)), text, move)

private fun MacrobenchmarkScope.moveUntil(target: BySelector, name: String, move: () -> Unit) {
    if (device.hasObject(target)) return
    repeat(MAX_MOVES) {
        move()
        if (device.wait(Until.hasObject(target), SETTLE_MS)) return
    }
    error("The focus never reached « $name »")
}

/** OK on a filter button opens its panel; ▼ and OK twice check and uncheck a box, Back closes the panel. */
private fun MacrobenchmarkScope.togglePanel(title: String) {
    device.pressDPadCenter()
    check(device.wait(Until.hasObject(By.text(title)), FOCUS_WAIT_MS)) { "The $title panel never opened" }
    device.pressDPadDown()
    // Checked, then unchecked: the languages saved stay the same from one run to the next.
    repeat(2) {
        device.pressDPadCenter()
        device.waitForIdle()
    }
    device.pressBack()
    device.waitForIdle()
}
