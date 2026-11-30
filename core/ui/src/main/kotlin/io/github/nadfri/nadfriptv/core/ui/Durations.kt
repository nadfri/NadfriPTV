package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** A duration as « 18 min » or « 1 h 16 », rounded up to the minute so « 0 min » never shows. */
@Composable
fun durationText(ms: Long): String {
    val minutes = ((ms + MINUTE_MS - 1) / MINUTE_MS).toInt()
    return if (minutes < MINUTES_PER_HOUR) {
        stringResource(R.string.duration_minutes, minutes)
    } else {
        stringResource(R.string.duration_hours, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
    }
}

/** A position in a video as on a player: « 47:12 », « 1:02:05 ». */
fun clockText(ms: Long): String {
    val seconds = ms / SECOND_MS
    val hours = seconds / SECONDS_PER_HOUR
    val minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
    val rest = seconds % SECONDS_PER_MINUTE
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, rest) else "%d:%02d".format(minutes, rest)
}

private const val SECOND_MS = 1_000L
private const val MINUTE_MS = 60_000L
private const val MINUTES_PER_HOUR = 60
private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_PER_HOUR = 3_600
