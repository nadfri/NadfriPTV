package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

/** How long a press may take to move the focus on a slow emulator before it counts as lost. */
private const val MOVE_WAIT_MS = 4_000L
private const val POLL_MS = 100L

/** A press whose focus did not move is made again, this many times at most. */
private const val PRESS_RETRIES = 2

/** Presses to reach a target: enough for the longest category column of the fake playlist. */
private const val MAX_PRESSES = 40

/** The focused element must not show it yet: the tree follows the focus a little late. */
private const val TARGET_CHECK_MS = 300L

/** The focused element containing a text equal to [label], case ignored (« FAVORIS » or « Favoris »). */
fun focusedLabel(label: String): BySelector =
    By.focused(true).hasDescendant(By.text(Pattern.compile("(?iu)\\Q$label\\E")))

/** The focused element containing a text starting with [prefix]. */
fun focusedText(prefix: String): BySelector = By.focused(true).hasDescendant(By.textStartsWith(prefix))

/** The focused element of the rail whose icon is described as [tab] (« Accueil », « Films »…). */
fun focusedTab(tab: String): BySelector = By.focused(true).hasDescendant(By.desc(tab))

/**
 * Presses [move] until [target] has the focus. Each press is awaited until the focus really moves, as the
 * tree follows it late on a slow device: a press lost on the way is made again, never one too many, which
 * would open the next row instead.
 */
fun MacrobenchmarkScope.pressUntilFocused(
    target: BySelector,
    name: String,
    maxPresses: Int = MAX_PRESSES,
    move: () -> Unit,
) {
    var presses = 0
    while (!device.wait(Until.hasObject(target), TARGET_CHECK_MS)) {
        check(presses++ < maxPresses) { "The focus never reached « $name », it is on ${focusSignature()}" }
        pressAndAwaitMove(move)
    }
}

/**
 * Presses [move] once and waits until the focus leaves the element it was on; if it stays, the press was
 * lost (eaten by a recomposition or an animation) and is made again. Returns false when the focus never
 * moved: the edge of a list, for instance.
 */
fun MacrobenchmarkScope.pressAndAwaitMove(move: () -> Unit): Boolean {
    device.waitForIdle()
    val before = focusSignature()
    repeat(PRESS_RETRIES + 1) {
        move()
        if (awaitFocusChange(before)) return true
    }
    return false
}

private fun MacrobenchmarkScope.awaitFocusChange(before: String?): Boolean {
    val end = System.currentTimeMillis() + MOVE_WAIT_MS
    while (System.currentTimeMillis() < end) {
        val now = focusSignature()
        if (now != null && now != before) return true
        Thread.sleep(POLL_MS)
    }
    return false
}

/** Where the focus is: the place and the texts of the focused element, null when none has it. */
fun MacrobenchmarkScope.focusSignature(): String? =
    try {
        device.findObject(By.focused(true))?.let { "${it.visibleBounds} «${texts(it)}»" }
    } catch (_: StaleObjectException) {
        null
    }

private fun texts(node: UiObject2): String =
    listOfNotNull(node.text, node.contentDescription)
        .plus(node.children.map(::texts))
        .filter { it.isNotEmpty() }
        .joinToString(" ")

/**
 * Walks the focus up or down a category [column], listed top to bottom, until [target] has it. The focused
 * row is read at each step, so a row skipped by a press counted twice is reached again from the other side.
 * A focus below the listed rows (a provider category further down) is walked up.
 */
fun MacrobenchmarkScope.focusInColumn(column: List<String>, target: String) {
    val goal = column.indexOf(target)
    require(goal >= 0) { "« $target » is not in the column" }
    var presses = 0
    while (!device.wait(Until.hasObject(focusedLabel(target)), TARGET_CHECK_MS)) {
        check(presses++ < MAX_PRESSES) { "The focus never reached « $target », it is on ${focusSignature()}" }
        val here = column.indexOfFirst { device.hasObject(focusedLabel(it)) }
        if (here in 0 until goal) {
            pressAndAwaitMove { device.pressDPadDown() }
        } else {
            pressAndAwaitMove { device.pressDPadUp() }
        }
    }
}
