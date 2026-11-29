package io.github.nadfri.nadfriptv

import android.os.StrictMode

/** Debug only: flags disk or network work on the main thread (AGENTS.md, performance rules). */
internal fun installStrictMode() {
    StrictMode.setThreadPolicy(
        StrictMode.ThreadPolicy
            .Builder()
            .detectAll()
            .penaltyLog()
            .build(),
    )
    StrictMode.setVmPolicy(
        StrictMode.VmPolicy
            .Builder()
            .detectAll()
            .penaltyLog()
            .build(),
    )
}
