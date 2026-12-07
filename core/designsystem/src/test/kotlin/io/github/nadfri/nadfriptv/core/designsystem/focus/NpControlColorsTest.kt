package io.github.nadfri.nadfriptv.core.designsystem.focus

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeId
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpThemeSettings
import io.github.nadfri.nadfriptv.core.designsystem.theme.contrastRatio
import io.github.nadfri.nadfriptv.core.designsystem.theme.npColors
import org.junit.Test

class NpControlColorsTest {
    private val amber = npColors(NpThemeSettings())
    private val graphite = npColors(NpThemeSettings(theme = NpThemeId.Graphite))

    @Test
    fun aRestingControlKeepsItsOwnColours() {
        val colors = amber.controlColors(focused = false, amber.accent, amber.onAccent)

        assertThat(colors).isEqualTo(NpControlColors(amber.accent, amber.onAccent))
    }

    @Test
    fun aFocusedControlFillsWithTheTextColour() {
        val primary = amber.controlColors(focused = true, amber.accent, amber.onAccent)
        val secondary = amber.controlColors(focused = true, amber.surface2, amber.textPrimary)

        assertThat(primary).isEqualTo(NpControlColors(amber.textPrimary, amber.background))
        assertThat(secondary).isEqualTo(NpControlColors(amber.textPrimary, amber.background))
    }

    @Test
    fun focusStillShowsWhenTheRestingFillIsAlreadyLight() {
        // Graphite's accent is near white: a white focus fill would look like no change at all.
        val focused = graphite.controlColors(focused = true, graphite.accent, graphite.onAccent)

        assertThat(focused.container).isNotEqualTo(graphite.accent)
        assertThat(focused).isEqualTo(NpControlColors(graphite.surface2, graphite.textPrimary))
    }

    @Test
    fun focusChangesThePrimaryButtonInEveryTheme() {
        NpThemeId.entries.forEach { theme ->
            listOf(false, true).forEach { highContrast ->
                val colors = npColors(NpThemeSettings(theme = theme, highContrast = highContrast))

                val focused = colors.controlColors(focused = true, colors.accent, colors.onAccent)

                assertWithMessage("$theme, high contrast $highContrast")
                    .that(contrastRatio(focused.container, colors.accent))
                    .isAtLeast(1.15f)
            }
        }
    }

    @Test
    fun selectedFocusedAndBothChoicesEachLookDifferent() {
        val selected = amber.choiceColors(focused = false, selected = true, amber.textSecondary)
        val focused = amber.choiceColors(focused = true, selected = false, amber.textSecondary)
        val both = amber.choiceColors(focused = true, selected = true, amber.textSecondary)

        assertThat(selected).isEqualTo(NpControlColors(amber.accentContainer, amber.accent))
        assertThat(focused).isEqualTo(NpControlColors(amber.textPrimary, amber.background))
        assertThat(both).isEqualTo(NpControlColors(amber.accent, amber.onAccent))
    }

    @Test
    fun aRestingChoiceHasNoFill() {
        val resting = amber.choiceColors(focused = false, selected = false, amber.textSecondary)

        assertThat(resting.container.alpha).isEqualTo(0f)
        assertThat(resting.content).isEqualTo(amber.textSecondary)
    }
}
