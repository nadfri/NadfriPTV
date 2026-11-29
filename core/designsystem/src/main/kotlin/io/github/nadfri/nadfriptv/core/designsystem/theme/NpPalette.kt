// Hex colour literals are the design tokens themselves (docs/SPEC-UX.md § 2), not magic numbers.
@file:Suppress("MagicNumber")

package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.nadfri.nadfriptv.core.designsystem.R

/** Raw colours of one theme, from docs/design/ParamThemes.dc.html. Secondary tones derive from the base ones. */
@Immutable
data class NpPalette(
    val background: Color,
    val surface2: Color,
    val accent: Color,
    val text: Color,
    val surface1: Color = lerp(background, surface2, 0.5f),
    val textSecondary: Color = lerp(text, background, 0.3f),
    val textTertiary: Color = lerp(text, background, 0.48f),
)

/** The 8 colour themes offered in Paramètres › Thèmes. Order = display order. */
enum class NpThemeId(
    @param:StringRes val nameRes: Int,
    @param:StringRes val moodRes: Int,
    val palette: NpPalette,
) {
    MidnightAmber(
        R.string.np_theme_midnight_amber,
        R.string.np_theme_midnight_amber_mood,
        NpPalette(
            background = Color(0xFF0A0C10),
            surface2 = Color(0xFF1A1E27),
            accent = Color(0xFFFFB547),
            text = Color(0xFFF2F4F8),
            surface1 = Color(0xFF12151C),
            textSecondary = Color(0xFFA9B0BE),
            textTertiary = Color(0xFF7C8494),
        ),
    ),
    NorthernLights(
        R.string.np_theme_northern_lights,
        R.string.np_theme_northern_lights_mood,
        NpPalette(Color(0xFF07110F), Color(0xFF122520), Color(0xFF5EF2B8), Color(0xFFE9F7F2)),
    ),
    Lagoon(
        R.string.np_theme_lagoon,
        R.string.np_theme_lagoon_mood,
        NpPalette(Color(0xFF061018), Color(0xFF10202F), Color(0xFF4CC9F0), Color(0xFFEAF4FA)),
    ),
    Ember(
        R.string.np_theme_ember,
        R.string.np_theme_ember_mood,
        NpPalette(Color(0xFF120A08), Color(0xFF24150F), Color(0xFFFF7A45), Color(0xFFF8EEEA)),
    ),
    MidnightLavender(
        R.string.np_theme_midnight_lavender,
        R.string.np_theme_midnight_lavender_mood,
        NpPalette(Color(0xFF0D0A16), Color(0xFF1C172B), Color(0xFFB79CFF), Color(0xFFF0ECFA)),
    ),
    NeonPink(
        R.string.np_theme_neon_pink,
        R.string.np_theme_neon_pink_mood,
        NpPalette(Color(0xFF12080F), Color(0xFF24111F), Color(0xFFFF6FB5), Color(0xFFFAEAF3)),
    ),
    Dune(
        R.string.np_theme_dune,
        R.string.np_theme_dune_mood,
        NpPalette(Color(0xFF14110C), Color(0xFF262016), Color(0xFFE8C27A), Color(0xFFF6F1E6)),
    ),
    Graphite(
        R.string.np_theme_graphite,
        R.string.np_theme_graphite_mood,
        NpPalette(Color(0xFF101112), Color(0xFF1F2123), Color(0xFFF2F3F5), Color(0xFFF2F3F5)),
    ),
}

internal val LiveRed = Color(0xFFFF5D52)
internal val SuccessGreen = Color(0xFF7FD69B)
