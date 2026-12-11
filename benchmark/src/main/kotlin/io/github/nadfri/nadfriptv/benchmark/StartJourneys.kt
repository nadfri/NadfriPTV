package io.github.nadfri.nadfriptv.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

private const val SCREEN_WAIT_MS = 10_000L
private const val MS_PER_S = 1_000L

/**
 * Fake Xtream server of docs/PLAN.md, on the Mac, reached through `adb reverse tcp:8085 tcp:8085`:
 * from Android 17 an app may not reach the local network (10.0.2.2) without a permission, the
 * device's own loopback stays open. Test values only: never a real provider here. Without its scheme:
 * the field already starts with « http:// ».
 */
private const val FAKE_SERVER = "127.0.0.1:8085"
private const val FAKE_USER = "demo"

// 50 000 entries: about a minute, sometimes past four on the phone emulator. The sync is awaited as long as
// its screen moves on; it fails once nothing changed for [SYNC_STALL_MS], or past [SYNC_MAX_MS] in all.
private const val SYNC_MAX_MS = 600_000L
private const val SYNC_STALL_MS = 120_000L
private const val SYNC_POLL_MS = 3_000L
private const val FORCE_EVERY_MS = 20_000L
private const val MAX_RETRIES = 3

/**
 * Starts the app on Home. A fresh install opens on Connexion: the fake playlist is then added. A
 * sync cut short by a previous iteration reopens on its own screen. Either way the whole sync is
 * awaited, so no import in the background skews the frames.
 */
fun MacrobenchmarkScope.startOnHome() {
    ensureLandscape()
    // A process left from the previous iteration would reopen on its last screen.
    killProcess()
    startActivityAndWait()
    if (device.wait(Until.hasObject(HOME), SCREEN_WAIT_MS)) return
    if (device.hasObject(By.text(CONNECTION_TITLE))) connectFakePlaylist()
    awaitSync()
    // « Commencer à regarder » has the focus: OK presses it once the whole library is there.
    device.pressDPadCenter()
    waitForHome()
}

/**
 * The screens are laid out for a TV: in portrait the Connexion form has no room left and shows nothing.
 * The phone emulator keeps a forced landscape size (`wm size 2400x1080`) that a rotation turns back
 * into portrait: the device is put back in landscape before anything else.
 */
fun MacrobenchmarkScope.ensureLandscape() {
    if (device.displayWidth > device.displayHeight) return
    device.setOrientationLandscape()
    device.waitForIdle()
    if (device.displayWidth > device.displayHeight) return
    // Natural landscape (forced size): back to rotation 0.
    device.setOrientationNatural()
    device.waitForIdle()
    check(device.displayWidth > device.displayHeight) {
        "The device stays in portrait (${device.displayWidth}x${device.displayHeight}): the screens need landscape"
    }
}

/**
 * Waits until « Votre bibliothèque est prête » while the sync screen moves on (its counters grow). Some
 * emulators never bring their virtual network up and WorkManager keeps the sync « En attente du réseau »:
 * the loopback to the fake server works all the same, its jobs are run by force. A failed sync is retried.
 */
private fun MacrobenchmarkScope.awaitSync() {
    val start = System.currentTimeMillis()
    var lastScreen = ""
    var lastChange = start
    var lastForce = 0L
    var retries = 0
    while (!device.wait(Until.hasObject(By.textContains("est prête")), SYNC_POLL_MS)) {
        val now = System.currentTimeMillis()
        // A crash (a database left by another branch, for instance) shows the launcher: no use waiting.
        check(device.hasObject(By.pkg(APP_PACKAGE))) {
            "The app left the screen during the sync, on: ${screenTexts()}"
        }
        val screen = screenTexts()
        if (screen != lastScreen) {
            lastScreen = screen
            lastChange = now
        }
        check(now - lastChange < SYNC_STALL_MS) { "Sync stalled for ${SYNC_STALL_MS / MS_PER_S} s on: $screen" }
        check(now - start < SYNC_MAX_MS) { "Sync never finished in ${SYNC_MAX_MS / MS_PER_S} s, on: $screen" }
        if ("En attente du réseau" in screen && now - lastForce > FORCE_EVERY_MS) {
            forceSyncJobs()
            lastForce = now
        }
        if (device.hasObject(By.text("Réessayer"))) {
            check(retries++ < MAX_RETRIES) { "Sync failed $MAX_RETRIES times, on: $screen" }
            pressUntilFocused(focusedText("Réessayer"), "Réessayer") { device.pressDPadDown() }
            device.pressDPadCenter()
        }
    }
}

/** Every text on screen, in order: changes as long as the sync counters move. */
private fun MacrobenchmarkScope.screenTexts(): String =
    try {
        device.findObjects(By.text(Pattern.compile(".+"))).joinToString(" | ") { it.text }
    } catch (_: StaleObjectException) {
        ""
    }

private fun MacrobenchmarkScope.forceSyncJobs() {
    val jobs = device.executeShellCommand("dumpsys jobscheduler")
    Regex("""JOB #u\d+a\d+/(\d+): \S+ $APP_PACKAGE/""")
        .findAll(jobs)
        .map { it.groupValues[1] }
        .distinct()
        .forEach { device.executeShellCommand("cmd jobscheduler run -f $APP_PACKAGE $it") }
}

private const val CONNECTION_TITLE = "Connectez votre playlist"

/**
 * Like a remote: the server field has the focus, ▼ and ▶ move between fields, then ▼ to « Se connecter ».
 * Each typed value is checked on screen and each move against the focus, so a key lost on a slow emulator
 * does not leave a field empty; the form is left once Connexion is gone.
 */
private fun MacrobenchmarkScope.connectFakePlaylist() {
    typeInField(FAKE_SERVER)
    pressAndAwaitMove { device.pressDPadDown() }
    typeInField(FAKE_USER)
    pressAndAwaitMove { device.pressDPadRight() }
    // The password is shown as dots: it cannot be checked on screen.
    device.executeShellCommand("input text $FAKE_USER")
    pressUntilFocused(focusedText("Se connecter"), "Se connecter") { device.pressDPadDown() }
    device.pressDPadCenter()
    check(device.wait(Until.gone(By.text(CONNECTION_TITLE)), SCREEN_WAIT_MS)) {
        "Connexion never left, on: ${screenTexts()}"
    }
}

/**
 * Types into the focused field without opening the on-screen keyboard, then checks the text is there (the
 * server field shows « http:// » in front).
 */
private fun MacrobenchmarkScope.typeInField(text: String) {
    device.executeShellCommand("input text $text")
    check(device.wait(Until.hasObject(By.textContains(text)), SCREEN_WAIT_MS)) {
        "« $text » never showed, on: ${screenTexts()}"
    }
}
