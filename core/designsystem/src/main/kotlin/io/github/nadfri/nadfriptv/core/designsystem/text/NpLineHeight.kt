package io.github.nadfri.nadfriptv.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

/** Height in pixels of one line of text in [style], to size a layout before laying it out. */
@Composable
fun rememberNpLineHeight(style: TextStyle): Int {
    val measurer = rememberTextMeasurer(cacheSize = 1)
    return remember(measurer, style) { measurer.measure("Ag", style, maxLines = 1).size.height }
}
