package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpColors
import io.github.nadfri.nadfriptv.core.designsystem.theme.contrastRatio

/**
 * Fill, content and outline colours of a control in its current state. The outline is transparent
 * except on a choice that is both focused and selected (see [choiceColors]).
 */
@Immutable
data class NpControlColors(
    val container: Color,
    val content: Color,
    val outline: Color = Color.Transparent,
)

/**
 * The focus of a control is its fill: a focused button, tab or row turns to the solid accent, so
 * nothing is drawn outside it and it can never overlap a neighbour. When the resting fill is already
 * that colour (Graphite's near-white accent), the focus inverts it instead, so focusing always changes
 * how the control looks.
 */
fun NpColors.controlColors(
    focused: Boolean,
    container: Color,
    content: Color,
): NpControlColors =
    when {
        !focused -> NpControlColors(container, content)
        contrastRatio(container.compositeOver(background), accent) < MIN_FOCUS_CONTRAST ->
            NpControlColors(surface2, textPrimary)
        else -> NpControlColors(accent, onAccent)
    }

/**
 * Colours of a choice in a list, a tab bar or the navigation rail: tinted when only selected, solid
 * accent when focused, and solid accent ringed with [choiceOutline] when both, so the focus never
 * hides which choice is the current one.
 */
fun NpColors.choiceColors(
    focused: Boolean,
    selected: Boolean,
    restingContent: Color,
): NpControlColors =
    when {
        focused && selected -> NpControlColors(accent, onAccent, choiceOutline)
        selected -> NpControlColors(accentContainer, accent)
        else -> controlColors(focused, background.copy(alpha = 0f), restingContent)
    }

/**
 * Ring of a focused selection: the accent darkened towards the background, a tone-on-tone mark that
 * tells the current choice apart without a white ring catching the eye.
 */
val NpColors.choiceOutline: Color
    get() = lerp(accent, background, OUTLINE_DARKNESS)

/** Paints [colors]: the fill, then the ring of a focused selection inside the same [shape]. */
fun Modifier.npControlFill(
    colors: NpControlColors,
    shape: Shape,
): Modifier {
    val filled = background(colors.container, shape)
    return if (colors.outline.alpha == 0f) filled else filled.border(ChoiceOutlineWidth, colors.outline, shape)
}

/**
 * Below this ratio the resting fill is the focus fill (Graphite's near-white accent). Kept low on
 * purpose: amber against the grey button fill is far above it, and the change of hue is plain to see.
 */
private const val MIN_FOCUS_CONTRAST = 1.15f

/** Share of the background mixed into the accent for the ring of a focused selection. */
private const val OUTLINE_DARKNESS = 0.35f

private val ChoiceOutlineWidth = 2.dp

/** Resting fill of every button: the text colour at low opacity, so the backdrop shows through. */
val NpColors.buttonFill: Color
    get() = textPrimary.copy(alpha = BUTTON_FILL_ALPHA)

private const val BUTTON_FILL_ALPHA = 0.10f
