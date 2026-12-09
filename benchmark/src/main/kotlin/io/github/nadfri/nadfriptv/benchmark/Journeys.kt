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

/**
 * Home, by its header (« Mis à jour il y a 22 h »): on a playlist already watched, « Continuer » and
 * « Nouveaux épisodes » push « Nouveautés » off the screen, where the remote cannot see it.
 */
private val HOME = By.text(Pattern.compile("Mis à jour .*|Nouvelles séries|Nouveaux films"))

fun MacrobenchmarkScope.waitForHome() {
    check(device.wait(Until.hasObject(HOME), WAIT_MS)) { "Home never appeared" }
}

/** From the content of a tab, opens another tab through the rail: ◀, then ▼ [steps] times, then OK. */
fun MacrobenchmarkScope.openTab(stepsDown: Int) {
    device.pressDPadLeft()
    repeat(stepsDown) { device.pressDPadDown() }
    device.pressDPadCenter()
    device.waitForIdle()
}

/**
 * Fake Xtream server of docs/PLAN.md, on the Mac, reached through `adb reverse tcp:8085 tcp:8085`:
 * from Android 17 an app may not reach the local network (10.0.2.2) without a permission, the
 * device's own loopback stays open. Test values only: never a real provider here. Without its scheme:
 * the field already starts with « http:// ».
 */
private const val FAKE_SERVER = "127.0.0.1:8085"
private const val FAKE_USER = "demo"

// 50 000 entries: about a minute, sometimes past two on a busy emulator.
private const val SYNC_WAIT_MS = 240_000L

/**
 * Starts the app on Home. A fresh install opens on Connexion: the fake playlist is then added. A
 * sync cut short by a previous iteration reopens on its own screen. Either way the whole sync is
 * awaited, so no import in the background skews the frames.
 */
fun MacrobenchmarkScope.startOnHome() {
    // A process left from the previous iteration would reopen on its last screen.
    killProcess()
    startActivityAndWait()
    if (device.wait(Until.hasObject(HOME), WAIT_MS)) return
    if (device.hasObject(By.text("Connectez votre playlist"))) connectFakePlaylist()
    forceSyncIfNoNetwork()
    // « Commencer à regarder » has the focus: OK presses it once the whole library is there.
    check(device.wait(Until.hasObject(By.textContains("est prête")), SYNC_WAIT_MS)) { "Sync never finished" }
    device.pressDPadCenter()
    waitForHome()
}

/**
 * Some emulators never bring their virtual network up, and WorkManager keeps the sync « En attente du
 * réseau ». The loopback to the fake server works all the same: its jobs are run by force.
 */
private fun MacrobenchmarkScope.forceSyncIfNoNetwork() {
    if (!device.wait(Until.hasObject(By.textContains("En attente du réseau")), WAIT_MS)) return
    val jobs = device.executeShellCommand("dumpsys jobscheduler")
    Regex("""JOB #u\d+a\d+/(\d+): \S+ $APP_PACKAGE/""")
        .findAll(jobs)
        .map { it.groupValues[1] }
        .distinct()
        .forEach { device.executeShellCommand("cmd jobscheduler run -f $APP_PACKAGE $it") }
}

/** Like a remote: the server field has the focus, ▼ and ▶ move between fields, then ▼ to « Se connecter ». */
private fun MacrobenchmarkScope.connectFakePlaylist() {
    typeInField(FAKE_SERVER)
    device.pressDPadDown()
    typeInField(FAKE_USER)
    device.pressDPadRight()
    typeInField(FAKE_USER)
    device.pressDPadDown()
    device.pressDPadCenter()
}

/** Types into the focused field without opening the on-screen keyboard. */
private fun MacrobenchmarkScope.typeInField(text: String) {
    device.executeShellCommand("input text $text")
}

/** Home → TV en direct, waiting for the channel list (« Thème 0 · 247 chaînes »). */
fun MacrobenchmarkScope.openLive() {
    waitForHome()
    openTab(stepsDown = 1)
    check(device.wait(Until.hasObject(By.textContains(" chaînes")), WAIT_MS)) { "Channel list never appeared" }
}

/** TV en direct → Guide TV, waiting for the grid: from the channels, ◀ reaches the categories, then the rail. */
fun MacrobenchmarkScope.openGuideFromLive() {
    device.pressDPadLeft()
    openTab(stepsDown = 1)
    waitForText("Aujourd")
}

/** Home → Films, waiting for the grid of the first category (« Films 0 · 625 films »). */
fun MacrobenchmarkScope.openMovies() {
    waitForHome()
    openTab(stepsDown = 3)
    check(device.wait(Until.hasObject(By.textContains(" films")), WAIT_MS)) { "Movie grid never appeared" }
}
