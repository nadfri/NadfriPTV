package io.github.nadfri.nadfriptv.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.nadfri.nadfriptv.core.designsystem.R
import java.text.NumberFormat
import java.util.Locale

/**
 * Formats whole numbers in the language the interface is shown in, not the device's: a French
 * screen on an English TV still reads « 6 500 chaînes », never « 6,500 chaînes ».
 */
@Composable
fun rememberNpNumberFormat(): NumberFormat {
    val tag = stringResource(R.string.np_number_locale)
    return remember(tag) { integerFormatFor(tag) }
}

internal fun integerFormatFor(languageTag: String): NumberFormat =
    NumberFormat.getIntegerInstance(
        Locale.forLanguageTag(languageTag),
    )
