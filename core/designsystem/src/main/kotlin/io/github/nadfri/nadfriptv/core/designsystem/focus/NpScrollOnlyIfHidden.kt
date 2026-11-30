package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens

/**
 * Scrolls a list or a page only as far as needed to show the focused element, [margin] pixels clear
 * of the edge so its ring and its scale stay visible. On TV, Compose otherwise moves every focused
 * element to 30 % of the height: a grid then jumps one whole row at each press instead of the focus
 * moving down it, and a page that already fits on screen shifts.
 */
@OptIn(ExperimentalFoundationApi::class)
class NpScrollOnlyIfHidden(
    private val margin: Float = 0f,
) : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float {
        val leading = offset - margin
        val trailing = offset + size + margin
        return when {
            leading >= 0 && trailing <= containerSize -> 0f
            leading < 0 || trailing - leading > containerSize -> leading
            else -> trailing - containerSize
        }
    }
}

/**
 * The spec every screen uses, set once by the theme. Lists reach [NpDimens.FocusRoom] past the screen
 * edge (see `npFocusRoom`): the margin covers that room, then keeps the focused item clear of the edge.
 */
@Composable
fun rememberNpScrollOnlyIfHidden(): NpScrollOnlyIfHidden {
    val density = LocalDensity.current
    return remember(density) { NpScrollOnlyIfHidden(with(density) { (NpDimens.FocusRoom + EdgeGap).toPx() }) }
}

private val EdgeGap = 20.dp
