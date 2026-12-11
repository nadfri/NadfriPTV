package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeId
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeSettings
import io.github.nadfri.nadfriptv.core.designsystem.theme.npColors
import org.junit.Test

class NpActionRowTest {
    @Test
    fun aFocusedActionTurnsTranslucentGreenWithoutRingInEveryTheme() {
        NpThemeId.entries.forEach { theme ->
            val colors = npColors(NpThemeSettings(theme = theme))
            val focused = colors.actionColors(focused = true)

            assertThat(focused.container.copy(alpha = 1f)).isEqualTo(colors.success)
            assertThat(focused.container.alpha).isLessThan(1f)
            assertThat(focused.container).isNotEqualTo(colors.accent)
            assertThat(focused.outline).isEqualTo(Color.Transparent)
        }
    }

    @Test
    fun aRestingActionIsOnlyItsText() {
        val colors = npColors(NpThemeSettings())
        val resting = colors.actionColors(focused = false)

        assertThat(resting.container.alpha).isEqualTo(0f)
        assertThat(resting.content).isEqualTo(colors.textSecondary)
    }
}
