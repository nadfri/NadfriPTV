package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

private val ConfirmKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

/**
 * Base of every Np control: focusable in all input modes, activated by OK / Enter on the remote,
 * and exposed to TalkBack as a click. Fires on key *up*, like Android TV, and only if the key went
 * down on this element, so the OK press that opened a screen never clicks the next focused item.
 */
fun Modifier.npClickable(
    interactionSource: MutableInteractionSource,
    role: Role,
    onClick: () -> Unit,
): Modifier =
    this
        .semantics(mergeDescendants = true) {
            this.role = role
            onClick {
                onClick()
                true
            }
        }.then(ConfirmKeyElement(onClick))
        .focusable(interactionSource = interactionSource)

private data class ConfirmKeyElement(
    val onClick: () -> Unit,
) : ModifierNodeElement<ConfirmKeyNode>() {
    override fun create() = ConfirmKeyNode(onClick)

    override fun update(node: ConfirmKeyNode) {
        node.onClick = onClick
    }
}

private class ConfirmKeyNode(
    var onClick: () -> Unit,
) : Modifier.Node(),
    KeyInputModifierNode {
    private var pressed = false

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.key !in ConfirmKeys) return false
        when (event.type) {
            KeyEventType.KeyDown -> pressed = true
            KeyEventType.KeyUp ->
                if (pressed) {
                    pressed = false
                    onClick()
                }
        }
        return true
    }

    override fun onPreKeyEvent(event: KeyEvent): Boolean = false
}
