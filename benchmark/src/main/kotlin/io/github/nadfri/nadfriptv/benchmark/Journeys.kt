package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

/** Package of the app under test. */
const val APP_PACKAGE = "io.github.nadfri.nadfriptv"

private const val WAIT_MS = 10_000L

/**
 * The app needs a synced playlist (the fake Xtream server of docs/PLAN.md): journeys start on Home.
 * Waits for a text, so each step starts once the screen is really there.
 */
fun MacrobenchmarkScope.waitForText(text: String) {
    check(device.wait(Until.hasObject(By.textStartsWith(text)), WAIT_MS)) { "« $text » never appeared" }
}

/** Waits for the heading of the grid of a category, « Films 0 · 625 films », case ignored. */
fun MacrobenchmarkScope.waitForHeading(category: String) {
    val heading = By.text(Pattern.compile("(?iu)\\Q$category\\E · .*"))
    check(device.wait(Until.hasObject(heading), WAIT_MS)) { "« $category · » never appeared" }
}

/**
 * Home, by its header (« Mis à jour il y a 22 h »): on a playlist already watched, « Continuer » and
 * « Nouveaux épisodes » push « Nouveautés » off the screen, where the remote cannot see it.
 */
internal val HOME = By.text(Pattern.compile("Mis à jour .*|Nouvelles séries|Nouveaux films"))

fun MacrobenchmarkScope.waitForHome() {
    check(device.wait(Until.hasObject(HOME), WAIT_MS)) { "Home never appeared" }
}

/** The rail's tabs, top to bottom, by the description of their icon. */
private val RAIL = listOf("Recherche", "Accueil", "TV en direct", "Guide TV", "Films", "Séries")

/**
 * From the content of the tab [from], opens the tab [to] through the rail: ◀ until the rail has the focus
 * (it opens on the current tab), ▲ or ▼ to the other one, then OK. Each press is checked against the focus,
 * as how many ◀ it takes depends on where the focus was left.
 */
fun MacrobenchmarkScope.openTab(
    from: String,
    to: String,
) {
    pressUntilFocused(focusedTab(from), from) { device.pressDPadLeft() }
    val down = RAIL.indexOf(to) > RAIL.indexOf(from)
    pressUntilFocused(focusedTab(to), to) { if (down) device.pressDPadDown() else device.pressDPadUp() }
    device.pressDPadCenter()
    device.waitForIdle()
}

/** Home → TV en direct, waiting for the channel list (« Thème 0 · 247 chaînes »). */
fun MacrobenchmarkScope.openLive() {
    waitForHome()
    openTab(from = "Accueil", to = "TV en direct")
    check(device.wait(Until.hasObject(By.textContains(" chaînes")), WAIT_MS)) { "Channel list never appeared" }
}

/** TV en direct → Guide TV, waiting for the grid. */
fun MacrobenchmarkScope.openGuideFromLive() {
    openTab(from = "TV en direct", to = "Guide TV")
    waitForText("Aujourd")
}

/** Home → Films, waiting for the grid of the first category (« Films 0 · 625 films »). */
fun MacrobenchmarkScope.openMovies() {
    waitForHome()
    openTab(from = "Accueil", to = "Films")
    check(device.wait(Until.hasObject(By.textContains(" films")), WAIT_MS)) { "Movie grid never appeared" }
}
