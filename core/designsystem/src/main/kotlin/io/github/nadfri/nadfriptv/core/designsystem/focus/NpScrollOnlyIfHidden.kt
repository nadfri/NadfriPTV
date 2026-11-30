package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec

/**
 * Scrolls a page only as far as needed to show the focused element. On TV, Compose otherwise moves
 * every focused element to 30 % of the height, which shifts a page that already fits on screen.
 */
@OptIn(ExperimentalFoundationApi::class)
object NpScrollOnlyIfHidden : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float {
        val trailing = offset + size
        return when {
            offset >= 0 && trailing <= containerSize -> 0f
            offset < 0 || size > containerSize -> offset
            else -> trailing - containerSize
        }
    }
}
