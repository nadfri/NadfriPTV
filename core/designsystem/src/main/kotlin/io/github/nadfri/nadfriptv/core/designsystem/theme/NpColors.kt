package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Resolved colours used by every Np component. Built by [npColors], never by hand in a screen. */
@Immutable
data class NpColors(
    val background: Color,
    val surface1: Color,
    val surface2: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val live: Color,
    /** Finished steps (sync rows). */
    val success: Color,
    /** The heart of a favourite: the same pink whatever the accent, so it never reads as « selected ». */
    val favorite: Color = FavoritePink,
)

private val FavoritePink = Color(0xFFFF5C8A)
