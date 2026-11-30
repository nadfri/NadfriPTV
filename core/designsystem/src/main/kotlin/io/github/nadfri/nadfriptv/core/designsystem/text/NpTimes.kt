package io.github.nadfri.nadfriptv.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.R
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

/** Clock times (« 20:45 ») in the interface language and the device's time zone. */
@Composable
fun rememberNpClockFormat(): DateFormat {
    val tag = stringResource(R.string.np_number_locale)
    return remember(tag) { clockFormatFor(tag) }
}

internal fun clockFormatFor(languageTag: String): DateFormat =
    DateFormat.getTimeInstance(DateFormat.SHORT, Locale.forLanguageTag(languageTag))

/** Short dates with the weekday (« sam. 29 nov. ») in the interface language. */
@Composable
fun rememberNpDayFormat(): DateFormat {
    val tag = stringResource(R.string.np_number_locale)
    return remember(tag) { dayFormatFor(tag) }
}

internal fun dayFormatFor(languageTag: String): DateFormat {
    val locale = Locale.forLanguageTag(languageTag)
    return SimpleDateFormat(
        android.text.format.DateFormat
            .getBestDateTimePattern(locale, "EEEdMMM"),
        locale,
    )
}
