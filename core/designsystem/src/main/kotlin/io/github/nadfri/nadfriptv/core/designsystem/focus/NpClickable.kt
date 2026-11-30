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
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

private val ConfirmKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

/**
 * Base of every Np control: focusable in all input modes, activated by OK / Enter on the remote,
 * and exposed to TalkBack as a click. Fires on key *up*, like Android TV, and only if the key went
 * down on this element, so the OK press that opened a screen never clicks the next focused item.
 * With [onLongClick], holding OK until the key repeats fires it instead of the click.
 */
fun Modifier.npClickable(
    interactionSource: MutableInteractionSource,
    role: Role,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
): Modifier =
    this
        .semantics(mergeDescendants = true) {
            this.role = role
            onClick {
                onClick()
                true
            }
            if (onLongClick != null) {
                onLongClick {
                    onLongClick()
                    true
                }
            }
        }.then(ConfirmKeyElement(onClick, onLongClick))
        .focusable(interactionSource = interactionSource)

private data class ConfirmKeyElement(
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)?,
) : ModifierNodeElement<ConfirmKeyNode>() {
    override fun create() = ConfirmKeyNode(onClick, onLongClick)

    override fun update(node: ConfirmKeyNode) {
        node.onClick = onClick
        node.onLongClick = onLongClick
    }
}

private class ConfirmKeyNode(
    var onClick: () -> Unit,
    var onLongClick: (() -> Unit)?,
) : Modifier.Node(),
    KeyInputModifierNode {
    private var pressed = false
    private var held = false

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.key !in ConfirmKeys) return false
        when (event.type) {
            KeyEventType.KeyDown -> onDown(event.nativeKeyEvent.repeatCount)
            KeyEventType.KeyUp -> onUp()
        }
        return true
    }

    private fun onDown(repeatCount: Int) {
        if (repeatCount == 0) {
            pressed = true
            held = false
            return
        }
        // The key repeats: OK is held down. Fires once, and the release that follows clicks nothing.
        val long = onLongClick
        if (pressed && !held && long != null) {
            held = true
            long()
        }
    }

    private fun onUp() {
        if (pressed && !held) onClick()
        pressed = false
        held = false
    }

    override fun onPreKeyEvent(event: KeyEvent): Boolean = false
}
