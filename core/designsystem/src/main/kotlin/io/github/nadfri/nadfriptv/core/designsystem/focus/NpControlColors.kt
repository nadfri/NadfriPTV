package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpColors
import io.github.nadfri.nadfriptv.core.designsystem.theme.contrastRatio

/** Fill and content colours of a control in its current state. */
@Immutable
data class NpControlColors(
    val container: Color,
    val content: Color,
)

/**
 * The focus of a control is its fill: a focused button, tab or row turns to the text colour with
 * dark content, so nothing is drawn outside it and it can never overlap a neighbour. When the resting
 * fill is already that light (the Graphite accent, a white selected tab), the focus inverts it instead,
 * so focusing always changes how the control looks.
 */
fun NpColors.controlColors(
    focused: Boolean,
    container: Color,
    content: Color,
): NpControlColors =
    when {
        !focused -> NpControlColors(container, content)
        contrastRatio(container.compositeOver(background), textPrimary) < MIN_FOCUS_CONTRAST ->
            NpControlColors(surface2, textPrimary)
        else -> NpControlColors(textPrimary, background)
    }

/**
 * Colours of a choice in a list or a tab bar. Selected and focused at once, it fills with the accent,
 * so the focus never hides which choice is the current one: tinted when only selected, light when only
 * focused, solid accent when both.
 */
fun NpColors.choiceColors(
    focused: Boolean,
    selected: Boolean,
    restingContent: Color,
): NpControlColors =
    when {
        focused && selected -> NpControlColors(accent, onAccent)
        selected -> NpControlColors(accentContainer, accent)
        else -> controlColors(focused, background.copy(alpha = 0f), restingContent)
    }

/**
 * Below this ratio the resting fill is the focus fill (Graphite's near-white accent). Kept low on
 * purpose: amber against white is only 1.6 but the change of hue is plain to see.
 */
private const val MIN_FOCUS_CONTRAST = 1.15f

/** Resting fill of every button: the text colour at low opacity, so the backdrop shows through. */
val NpColors.buttonFill: Color
    get() = textPrimary.copy(alpha = BUTTON_FILL_ALPHA)

private const val BUTTON_FILL_ALPHA = 0.10f
