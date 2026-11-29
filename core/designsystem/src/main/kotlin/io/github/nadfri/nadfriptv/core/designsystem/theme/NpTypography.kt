package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography
import io.github.nadfri.nadfriptv.core.designsystem.R

/** Headings: Space Grotesk. Fonts are bundled (no Play Services on Fire TV for downloadable fonts). */
val SpaceGrotesk =
    FontFamily(
        Font(R.font.spacegrotesk_medium, FontWeight.Medium),
        Font(R.font.spacegrotesk_semibold, FontWeight.SemiBold),
        Font(R.font.spacegrotesk_bold, FontWeight.Bold),
    )

/** Body text: Inter. */
val Inter =
    FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
    )

private val TightHeading = (-0.02).em

/**
 * Mockup sizes are in px on a 1920 × 1080 canvas = 960 × 540 dp, so 1 sp = 2 px.
 * Smallest text is 11 sp (22 px), the TV readability floor from docs/SPEC-UX.md § 1.
 */
internal val NpTypography =
    Typography(
        displayLarge = heading(28, FontWeight.SemiBold),
        displayMedium = heading(24, FontWeight.SemiBold),
        displaySmall = heading(22, FontWeight.SemiBold),
        headlineLarge = heading(22, FontWeight.SemiBold),
        headlineMedium = heading(18, FontWeight.SemiBold),
        headlineSmall = heading(16, FontWeight.SemiBold),
        titleLarge = body(15, FontWeight.SemiBold),
        titleMedium = body(13, FontWeight.SemiBold),
        titleSmall = body(12, FontWeight.SemiBold),
        bodyLarge = body(13, FontWeight.Normal),
        bodyMedium = body(12, FontWeight.Normal),
        bodySmall = body(11, FontWeight.Normal),
        labelLarge = body(13, FontWeight.SemiBold),
        labelMedium = body(11, FontWeight.SemiBold),
        labelSmall = body(11, FontWeight.Medium),
    )

private fun heading(
    size: Int,
    weight: FontWeight,
) = TextStyle(fontFamily = SpaceGrotesk, fontWeight = weight, fontSize = size.sp, letterSpacing = TightHeading)

private fun body(
    size: Int,
    weight: FontWeight,
) = TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size.sp)
