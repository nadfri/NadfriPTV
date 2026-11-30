package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** How long ago something happened, in the largest whole unit (« il y a 3 h »). */
internal sealed interface Elapsed {
    data object JustNow : Elapsed

    data class Minutes(val value: Int) : Elapsed

    data class Hours(val value: Int) : Elapsed

    data class Days(val value: Int) : Elapsed

    companion object {
        fun between(then: Long, now: Long): Elapsed {
            val minutes = ((now - then).coerceAtLeast(0) / MINUTE_MS).toInt()
            return when {
                minutes < 1 -> JustNow
                minutes < MINUTES_PER_HOUR -> Minutes(minutes)
                minutes < MINUTES_PER_DAY -> Hours(minutes / MINUTES_PER_HOUR)
                else -> Days(minutes / MINUTES_PER_DAY)
            }
        }
    }
}

@Composable
internal fun elapsedText(then: Long, now: Long): String =
    when (val elapsed = Elapsed.between(then, now)) {
        Elapsed.JustNow -> stringResource(R.string.time_just_now)
        is Elapsed.Minutes -> stringResource(R.string.time_minutes_ago, elapsed.value)
        is Elapsed.Hours -> stringResource(R.string.time_hours_ago, elapsed.value)
        is Elapsed.Days -> stringResource(R.string.time_days_ago, elapsed.value)
    }

/** A duration as « 18 min » or « 1 h 16 », rounded up to the minute so « 0 min » never shows. */
@Composable
internal fun durationText(ms: Long): String {
    val minutes = ((ms + MINUTE_MS - 1) / MINUTE_MS).toInt()
    return if (minutes < MINUTES_PER_HOUR) {
        stringResource(R.string.duration_minutes, minutes)
    } else {
        stringResource(R.string.duration_hours, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
    }
}

private const val MINUTE_MS = 60_000L
private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
