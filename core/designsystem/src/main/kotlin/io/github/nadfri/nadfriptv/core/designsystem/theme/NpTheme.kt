package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import io.github.nadfri.nadfriptv.core.designsystem.component.LocalNpMarkMeasurer
import io.github.nadfri.nadfriptv.core.designsystem.component.MARK_CACHE_SIZE
import io.github.nadfri.nadfriptv.core.designsystem.focus.rememberNpScrollOnlyIfHidden

/** Motion preferences. [reduced] = « animations réduites » in settings: no scale, no animated transitions. */
@Immutable
data class NpMotion(
    val reduced: Boolean,
)

private val LocalNpColors = staticCompositionLocalOf { npColors(NpThemeSettings()) }
private val LocalNpMotion = staticCompositionLocalOf { NpMotion(reduced = false) }

/** Root theme. Every screen is wrapped in it once, in :app. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NpTheme(
    settings: NpThemeSettings = NpThemeSettings(),
    content: @Composable () -> Unit,
) {
    val colors = remember(settings) { npColors(settings) }
    val motion = remember(settings.reducedMotion) { NpMotion(settings.reducedMotion) }
    val scheme =
        remember(colors) {
            darkColorScheme(
                primary = colors.accent,
                onPrimary = colors.onAccent,
                background = colors.background,
                onBackground = colors.textPrimary,
                surface = colors.surface1,
                onSurface = colors.textPrimary,
                surfaceVariant = colors.surface2,
                onSurfaceVariant = colors.textSecondary,
            )
        }
    CompositionLocalProvider(
        LocalNpColors provides colors,
        LocalNpMotion provides motion,
        // Lists scroll only when the focus would leave the screen: no grid jumping a row at each press.
        LocalBringIntoViewSpec provides rememberNpScrollOnlyIfHidden(),
        LocalNpMarkMeasurer provides rememberTextMeasurer(MARK_CACHE_SIZE),
    ) {
        MaterialTheme(colorScheme = scheme, typography = NpTypography) {
            CompositionLocalProvider(LocalContentColor provides colors.textPrimary, content = content)
        }
    }
}

/** Accessors for the current theme values, e.g. `NpTheme.colors.accent`. */
object NpTheme {
    val colors: NpColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNpColors.current

    val motion: NpMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalNpMotion.current
}
