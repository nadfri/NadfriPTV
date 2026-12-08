package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.focus.choiceColors
import io.github.nadfri.nadfriptv.core.designsystem.focus.controlColors
import io.github.nadfri.nadfriptv.core.designsystem.focus.npClickable
import io.github.nadfri.nadfriptv.core.designsystem.focus.npControlFill
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import kotlinx.coroutines.launch

/**
 * A filter that opens its panel (« Langues : Français ▾ »). Tinted with the accent while it narrows
 * what is shown ([active]), like a selected tab, so a filter left on never goes unnoticed.
 */
@Composable
fun NpFilterButton(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val choice = colors.choiceColors(focused, active, colors.textSecondary)
    Row(
        modifier =
            modifier
                .height(FilterHeight)
                .npControlFill(choice.copy(container = choice.container.orFill(colors.surface1)), NpDimens.TabsShape)
                .npClickable(interaction, Role.Button, onClick)
                .padding(horizontal = NpDimens.SpaceM),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = choice.content, maxLines = 1)
        Icon(NpIcons.ChevronDown, contentDescription = null, tint = choice.content, modifier = Modifier.size(14.dp))
    }
}

/** A transparent resting fill shows the panel's surface instead, as the tabs beside it do. */
private fun Color.orFill(fill: Color) = if (alpha == 0f) fill else this

/**
 * A box to check in a list (a language, a quality), with how many titles it stands for on the right.
 * OK checks or unchecks it; the check mark is drawn in the accent.
 */
@Composable
fun NpCheckRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    count: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = NpTheme.colors
    val (container, content) = colors.controlColors(focused, colors.background.copy(alpha = 0f), colors.textPrimary)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = NpDimens.RowHeight)
                .background(container, NpDimens.MediumShape)
                .semantics { toggleableState = ToggleableState(checked) }
                .npClickable(interaction, Role.Checkbox, onToggle)
                .padding(horizontal = NpDimens.SpaceM, vertical = NpDimens.SpaceS),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckBox(checked, if (focused) content else colors.accent, content)
        Text(label, style = MaterialTheme.typography.titleSmall, color = content, modifier = Modifier.weight(1f))
        if (count != null) {
            Text(
                count,
                style = MaterialTheme.typography.bodySmall,
                color = if (focused) content else colors.textTertiary,
            )
        }
    }
}

@Composable
private fun CheckBox(checked: Boolean, fill: Color, outline: Color) {
    val colors = NpTheme.colors
    Box(
        Modifier
            .size(BoxSize)
            .then(
                if (checked) {
                    Modifier.background(fill, CheckShape)
                } else {
                    Modifier.border(1.5.dp, outline.copy(alpha = UNCHECKED_ALPHA), CheckShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            val mark = if (fill == colors.accent) colors.onAccent else colors.accent
            Icon(NpIcons.Check, contentDescription = null, tint = mark, modifier = Modifier.size(12.dp))
        }
    }
}

/**
 * A panel along the right edge, over the screen (the filters of the search). It slides in from the edge
 * while the screen dims, and back out (at once with « animations réduites »). The focus stays in it, as
 * in the settings of the player; the screen closes it on Back. While it slides out it lets the focus go.
 */
@Composable
fun BoxScope.NpSidePanel(
    visible: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduced = NpTheme.motion.reduced
    val fade = tween<Float>(PANEL_MS)
    val slide = tween<IntOffset>(PANEL_MS)
    AnimatedVisibility(
        visible,
        Modifier.matchParentSize(),
        enter = if (reduced) EnterTransition.None else fadeIn(fade),
        exit = if (reduced) ExitTransition.None else fadeOut(fade),
    ) {
        Box(Modifier.fillMaxSize().background(NpTheme.colors.background.copy(alpha = SCRIM_ALPHA)))
    }
    AnimatedVisibility(
        visible,
        modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        enter = if (reduced) EnterTransition.None else slideInHorizontally(slide) { it } + fadeIn(fade),
        exit = if (reduced) ExitTransition.None else slideOutHorizontally(slide) { it } + fadeOut(fade),
    ) {
        SidePanelColumn(visible, title, content)
    }
}

@Composable
private fun SidePanelColumn(
    visible: Boolean,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NpTheme.colors
    val panel = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val held = remember { booleanArrayOf(false) }
    val open by rememberUpdatedState(visible)
    Column(
        Modifier
            .width(PanelWidth)
            .fillMaxHeight()
            .background(colors.surface1)
            .border(1.dp, colors.textPrimary.copy(alpha = 0.1f))
            .focusRequester(panel)
            // A row gone with the focus (its list changed) must not leave it to the screen behind.
            .onFocusChanged {
                if (open && held[0] && !it.hasFocus) scope.launch { runCatching { panel.requestFocus() } }
                held[0] = it.hasFocus
            }
            // Open, the arrows never leave the panel for the screen behind it; closing, nothing comes in.
            .focusProperties {
                onExit = { if (open) cancelFocusChange() }
                onEnter = { if (!open) cancelFocusChange() }
            }.focusGroup()
            .padding(horizontal = NpDimens.SpaceL, vertical = NpDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceM),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
            content = content,
        )
    }
}

private val FilterHeight = 36.dp
private val BoxSize = 18.dp
private val CheckShape = RoundedCornerShape(4.dp)

/** About a quarter of the screen: wide enough for the quality shortcuts side by side (212 dp). */
private val PanelWidth = 248.dp
private const val UNCHECKED_ALPHA = 0.5f
private const val SCRIM_ALPHA = 0.6f

/** Short: the panel is there to be used, not watched (and the old boxes draw slowly). */
private const val PANEL_MS = 200
