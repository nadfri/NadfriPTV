package io.github.nadfri.nadfriptv.core.player.external

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Video players installed on the device, VLC and MX Player first. An interface so screens are tested with a fake. */
fun interface InstalledPlayers {
    fun list(): List<ExternalPlayerApp>
}

internal class PackageManagerPlayers
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : InstalledPlayers {
        override fun list(): List<ExternalPlayerApp> {
            val pm = context.packageManager
            val probe = Intent(Intent.ACTION_VIEW).setDataAndType(PROBE_URL.toUri(), "video/*")
            return pm
                .queryIntentActivities(probe, 0)
                .map { it.activityInfo }
                .filter { it.packageName != context.packageName && ExternalPlayers.isPlayer(it.packageName) }
                .distinctBy { it.packageName }
                .map { ExternalPlayerApp(it.packageName, it.loadLabel(pm).toString()) }
                .sortedWith(compareBy({ it.kind.ordinal }, { it.label.lowercase() }))
        }

        private companion object {
            const val PROBE_URL = "http://example.invalid/video.mp4"
        }
    }
