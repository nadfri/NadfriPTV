// Ratios and thresholds come from WCAG 2.x; they are definitions, not magic numbers.
@file:Suppress("MagicNumber")

package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/** What the user picked in Paramètres › Thèmes. Persisted by :core:datastore (plan step 10). */
@Immutable
data class NpThemeSettings(
    val theme: NpThemeId = NpThemeId.MidnightAmber,
    val customAccent: Color? = null,
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false,
)

/** Resolves the colours of a theme, applying the custom accent and the high-contrast mode. */
fun npColors(settings: NpThemeSettings): NpColors {
    val palette = settings.theme.palette
    val accent = settings.customAccent ?: palette.accent
    return if (settings.highContrast) {
        NpColors(
            background = Color.Black,
            surface1 = Color(0xFF141414),
            surface2 = Color(0xFF262626),
            textPrimary = Color.White,
            textSecondary = Color(0xFFE6E6E6),
            textTertiary = Color(0xFFC8C8C8),
            accent = accent,
            onAccent = contentColorOn(accent),
            accentContainer = accent.copy(alpha = 0.24f),
            live = LiveRed,
            success = SuccessGreen,
        )
    } else {
        NpColors(
            background = palette.background,
            surface1 = palette.surface1,
            surface2 = palette.surface2,
            textPrimary = palette.text,
            textSecondary = palette.textSecondary,
            textTertiary = palette.textTertiary,
            accent = accent,
            onAccent = contentColorOn(accent),
            accentContainer = accent.copy(alpha = 0.14f),
            live = LiveRed,
            success = SuccessGreen,
        )
    }
}

/** Text colour to put on a filled [background]: whichever of near-black or white contrasts more. */
fun contentColorOn(background: Color): Color {
    val dark = Color(0xFF14100A)
    return if (contrastRatio(dark, background) >= contrastRatio(Color.White, background)) dark else Color.White
}

/** WCAG contrast ratio between two opaque colours, from 1.0 (none) to 21.0 (black on white). */
fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance() + 0.05f
    val b = second.luminance() + 0.05f
    return max(a, b) / min(a, b)
}
