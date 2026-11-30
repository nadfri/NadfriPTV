package io.github.nadfri.nadfriptv.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.R
import java.text.DateFormat
import java.util.Locale

/** Clock times (« 20:45 ») in the interface language and the device's time zone. */
@Composable
fun rememberNpClockFormat(): DateFormat {
    val tag = stringResource(R.string.np_number_locale)
    return remember(tag) { clockFormatFor(tag) }
}

internal fun clockFormatFor(languageTag: String): DateFormat =
    DateFormat.getTimeInstance(DateFormat.SHORT, Locale.forLanguageTag(languageTag))
