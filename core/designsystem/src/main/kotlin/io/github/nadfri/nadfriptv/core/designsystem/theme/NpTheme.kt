package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

private val LocalNpColors = staticCompositionLocalOf { NpColors() }

/**
 * Root theme of the app. Step 1 provides the default colours only;
 * typography, shapes and the 8 themes come in plan step 2.
 */
@Composable
fun NpTheme(
    colors: NpColors = NpColors(),
    content: @Composable () -> Unit,
) {
    val scheme =
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface1,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary,
        )
    CompositionLocalProvider(LocalNpColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

object NpTheme {
    val colors: NpColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNpColors.current
}
