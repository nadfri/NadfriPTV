package io.github.nadfri.nadfriptv.core.player.external

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.core.net.toUri
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResult

/** How NadfriPTV talks to a player: VLC and MX Player hand the position back, others do not. */
enum class ExternalPlayerKind { VLC, MX_PLAYER, OTHER }

/** An installed video player the user can choose in « Lire avec… ». */
data class ExternalPlayerApp(val packageName: String, val label: String) {
    val kind: ExternalPlayerKind get() = ExternalPlayers.kindOf(packageName)
}

/**
 * Intents to open a stream in an external player at a position, and how to read what it returns
 * (SPEC-UX § 6). Contracts checked on 2026-11-30:
 * - VLC, wiki.videolan.org/Android_Player_Intents: extras `title`, `from_start`, `position` (ms, long);
 *   result `RESULT_OK` with `extra_position` and `extra_duration` (ms, long).
 * - MX Player, sites.google.com/site/mxvpen/api: activity class required for an http result; extras
 *   `title`, `position` (ms, int), `return_result`; result `RESULT_OK` with `position` and `duration`
 *   (ms, int, absent when played to the end) and `end_by` (`user` or `playback_completion`),
 *   `RESULT_CANCELED` when nothing played, `RESULT_FIRST_USER` on error.
 */
object ExternalPlayers {
    const val VLC = "org.videolan.vlc"
    const val MX_FREE = "com.mxtech.videoplayer.ad"
    const val MX_PRO = "com.mxtech.videoplayer.pro"
    private const val MX_FREE_ACTIVITY = "com.mxtech.videoplayer.ad.ActivityScreen"
    private const val MX_PRO_ACTIVITY = "com.mxtech.videoplayer.ActivityScreen"
    private const val VLC_ACTIVITY = "org.videolan.vlc.gui.video.VideoPlayerActivity"
    private const val VIDEO_MIME = "video/*"
    private const val MX_END_BY_COMPLETION = "playback_completion"

    /**
     * Android TV answers any intent nobody handles with an empty stub (« None » in the list):
     * it is not a player.
     */
    private val NotPlayers = setOf("com.android.tv.frameworkpackagestubs")

    fun isPlayer(packageName: String): Boolean = packageName !in NotPlayers

    /**
     * False for VLC: asked for a result inside NadfriPTV's task, its TV interface reopens itself in
     * a task of its own and stops at once (Android TV 14, VLC 3.7). It is opened on its own and
     * its position estimated, like other players'.
     */
    fun handsBackResult(app: ExternalPlayerApp): Boolean = app.kind != ExternalPlayerKind.VLC

    /** True when coming back gives the exact position (MX Player); others' is estimated. */
    fun returnsPosition(app: ExternalPlayerApp): Boolean = handsBackResult(app) && app.kind != ExternalPlayerKind.OTHER

    fun kindOf(packageName: String): ExternalPlayerKind =
        when (packageName) {
            VLC -> ExternalPlayerKind.VLC
            MX_FREE, MX_PRO -> ExternalPlayerKind.MX_PLAYER
            else -> ExternalPlayerKind.OTHER
        }

    /**
     * Intents to try in order: VLC and MX Player are first asked by activity name, then by package
     * only if that activity moved in a newer version. By package alone, VLC goes through a start
     * screen that closes at once: the result came back before anything played, and NadfriPTV left.
     */
    fun intents(app: ExternalPlayerApp, url: String, title: String, startMs: Long): List<Intent> {
        val base =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(url.toUri(), VIDEO_MIME)
                .setPackage(app.packageName)
                .putExtra("title", title)
        return when (app.kind) {
            ExternalPlayerKind.VLC -> {
                val vlc =
                    base
                        .putExtra("position", startMs)
                        .putExtra("from_start", startMs <= 0)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                listOf(Intent(vlc).setClassName(app.packageName, VLC_ACTIVITY), vlc)
            }
            ExternalPlayerKind.MX_PLAYER -> {
                val mx = base.putExtra("return_result", true)
                if (startMs > 0) mx.putExtra("position", startMs.toInt())
                val activity = if (app.packageName == MX_PRO) MX_PRO_ACTIVITY else MX_FREE_ACTIVITY
                listOf(Intent(mx).setClassName(app.packageName, activity), mx)
            }
            // No standard here: mpv and several others read MX Player's `position` (int, ms).
            ExternalPlayerKind.OTHER -> listOf(if (startMs > 0) base.putExtra("position", startMs.toInt()) else base)
        }
    }

    fun result(app: ExternalPlayerApp, resultCode: Int, data: Intent?): ExternalResult {
        val extras = data?.extras
        return when (app.kind) {
            ExternalPlayerKind.VLC ->
                if (resultCode == Activity.RESULT_OK) {
                    extras
                        .millis(
                            "extra_position",
                        )?.let { ExternalResult.Reported(it, extras.millis("extra_duration")) }
                        ?: ExternalResult.Unreported
                } else {
                    ExternalResult.Failed
                }
            ExternalPlayerKind.MX_PLAYER ->
                when {
                    resultCode != Activity.RESULT_OK -> ExternalResult.Failed
                    extras?.getString("end_by") == MX_END_BY_COMPLETION -> ExternalResult.Completed
                    else ->
                        extras.millis("position")?.let { ExternalResult.Reported(it, extras.millis("duration")) }
                            ?: ExternalResult.Unreported
                }
            // Most players return RESULT_CANCELED whatever happened: only the time away tells.
            ExternalPlayerKind.OTHER -> ExternalResult.Unreported
        }
    }

    /** VLC sends longs and MX Player ints: read either. */
    @Suppress("DEPRECATION")
    private fun Bundle?.millis(key: String): Long? = (this?.get(key) as? Number)?.toLong()
}
