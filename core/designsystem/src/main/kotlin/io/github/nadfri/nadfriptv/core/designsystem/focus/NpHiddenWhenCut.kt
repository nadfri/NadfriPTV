package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.unit.Dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens

/**
 * Not drawn while the screen cuts it: past its top or bottom edge, less [inset] (the safe area). For a
 * row of cards in a page that scrolls: the page shows its title, the cards come whole once it scrolls
 * to them. It stays focusable, and focus scrolls it into view. Nothing recomposes as the page scrolls.
 */
fun Modifier.npHiddenWhenCut(inset: Dp = NpDimens.SafeVertical): Modifier = this then HiddenWhenCutElement(inset)

private data class HiddenWhenCutElement(val inset: Dp) : ModifierNodeElement<HiddenWhenCutNode>() {
    override fun create() = HiddenWhenCutNode(inset)

    override fun update(node: HiddenWhenCutNode) {
        node.inset = inset
    }
}

private class HiddenWhenCutNode(var inset: Dp) :
    Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode {
    private var cut = false

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val root = coordinates.findRootCoordinates()
        val bounds = root.localBoundingBoxOf(coordinates, clipBounds = false)
        val edge = with(requireDensity()) { inset.toPx() }
        val now = isCut(bounds.top, bounds.bottom, root.size.height.toFloat(), edge)
        if (now != cut) {
            cut = now
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        if (!cut) drawContent()
    }
}

/** Whether something from [top] to [bottom] crosses the edges of a screen [height] high, less [inset]. */
internal fun isCut(
    top: Float,
    bottom: Float,
    height: Float,
    inset: Float,
): Boolean = top < inset || bottom > height - inset
