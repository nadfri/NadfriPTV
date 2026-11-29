package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class NpColorSchemeTest {
    @Test
    fun defaultThemeUsesTheSpecTokens() {
        val colors = npColors(NpThemeSettings())

        assertThat(colors.background).isEqualTo(Color(0xFF0A0C10))
        assertThat(colors.surface1).isEqualTo(Color(0xFF12151C))
        assertThat(colors.surface2).isEqualTo(Color(0xFF1A1E27))
        assertThat(colors.textPrimary).isEqualTo(Color(0xFFF2F4F8))
        assertThat(colors.textSecondary).isEqualTo(Color(0xFFA9B0BE))
        assertThat(colors.textTertiary).isEqualTo(Color(0xFF7C8494))
        assertThat(colors.accent).isEqualTo(Color(0xFFFFB547))
        assertThat(colors.live).isEqualTo(Color(0xFFFF5D52))
    }

    @Test
    fun customAccentReplacesTheThemeAccent() {
        val violet = Color(0xFF7B2CBF)

        val colors = npColors(NpThemeSettings(theme = NpThemeId.Lagoon, customAccent = violet))

        assertThat(colors.accent).isEqualTo(violet)
        assertThat(colors.background).isEqualTo(NpThemeId.Lagoon.palette.background)
    }

    @Test
    fun textOnAccentIsDarkOnLightAccentsAndWhiteOnDarkOnes() {
        assertThat(contentColorOn(Color(0xFFFFB547))).isNotEqualTo(Color.White)
        assertThat(contentColorOn(Color(0xFF1E3A8A))).isEqualTo(Color.White)
    }

    @Test
    fun highContrastUsesPureBlackAndWhiteButKeepsTheAccent() {
        val colors = npColors(NpThemeSettings(theme = NpThemeId.Dune, highContrast = true))

        assertThat(colors.background).isEqualTo(Color.Black)
        assertThat(colors.textPrimary).isEqualTo(Color.White)
        assertThat(colors.accent).isEqualTo(NpThemeId.Dune.palette.accent)
    }

    @Test
    fun everyThemeKeepsTextReadableOnATvScreen() {
        for (theme in NpThemeId.entries) {
            for (highContrast in listOf(false, true)) {
                val c = npColors(NpThemeSettings(theme = theme, highContrast = highContrast))
                val name = "$theme highContrast=$highContrast"
                assertWithMessage("$name primary text").that(contrastRatio(c.textPrimary, c.background)).isAtLeast(7f)
                assertWithMessage(
                    "$name secondary text",
                ).that(contrastRatio(c.textSecondary, c.surface2)).isAtLeast(4.5f)
                assertWithMessage("$name text on accent").that(contrastRatio(c.onAccent, c.accent)).isAtLeast(4.5f)
                assertWithMessage("$name focus ring").that(contrastRatio(c.accent, c.background)).isAtLeast(3f)
            }
        }
    }

    @Test
    fun contrastRatioMatchesWcagReferenceValues() {
        assertThat(contrastRatio(Color.Black, Color.White)).isWithin(0.01f).of(21f)
        assertThat(contrastRatio(Color.White, Color.White)).isWithin(0.01f).of(1f)
    }
}
