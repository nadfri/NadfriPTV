// Hex colour literals are the design tokens themselves (docs/SPEC-UX.md § 2), not magic numbers.
@file:Suppress("MagicNumber")

package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Colour tokens of the default theme "Ambre de minuit" (docs/SPEC-UX.md § 2). */
@Immutable
data class NpColors(
    val background: Color = Color(0xFF0A0C10),
    val surface1: Color = Color(0xFF12151C),
    val surface2: Color = Color(0xFF1A1E27),
    val textPrimary: Color = Color(0xFFF2F4F8),
    val textSecondary: Color = Color(0xFFA9B0BE),
    val textTertiary: Color = Color(0xFF7C8494),
    val accent: Color = Color(0xFFFFB547),
    val onAccent: Color = Color(0xFF1A1205),
    val live: Color = Color(0xFFFF5D52),
)
