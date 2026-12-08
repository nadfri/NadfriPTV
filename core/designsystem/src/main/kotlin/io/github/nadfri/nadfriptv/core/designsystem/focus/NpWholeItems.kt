package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A lazy list or grid whose items are only ever seen whole. An item cut by the top or the bottom of
 * the visible area (between the content paddings) is not drawn, and focusing an item scrolls just
 * enough to show it whole, together with the title above it ([npWholeItem]'s `top`).
 *
 * The list must not scroll by itself on focus: provide [NpNoFocusScroll] as its `LocalBringIntoViewSpec`.
 */
@Stable
abstract class NpWholeItems internal constructor(private val scope: CoroutineScope) {
    /** Start and end of the item at [index] in the visible area, null when it is not laid out on screen. */
    internal abstract fun bounds(index: Int): IntRange?

    /** End of the visible area, before the bottom content padding. */
    internal abstract val visibleEnd: Int

    internal abstract suspend fun scrollBy(pixels: Int)

    internal abstract suspend fun scrollTo(index: Int)

    /** Whether the item at [index] is cut by an edge of the visible area, or out of it. */
    fun isCut(index: Int): Boolean {
        val item = bounds(index) ?: return true
        return item.first < 0 || item.last > visibleEnd
    }

    /** Shows the items from [top] to [index] whole: the focused one and the title above it. */
    fun show(
        index: Int,
        top: Int = index,
    ) {
        scope.launch {
            val first = bounds(top)
            val last = bounds(index)
            if (first == null || last == null) {
                scrollTo(top)
            } else {
                val distance = wholeItemScroll(first.first, last.last, visibleEnd)
                if (distance != 0) scrollBy(distance)
            }
        }
    }
}

/**
 * How far to scroll so that what spans [start] to [end] shows whole in `0..visibleEnd`: as little as
 * possible, and its start first when it is taller than the visible area.
 */
internal fun wholeItemScroll(
    start: Int,
    end: Int,
    visibleEnd: Int,
): Int =
    when {
        start < 0 -> start
        end > visibleEnd -> minOf(end - visibleEnd, start)
        else -> 0
    }

@Composable
fun rememberNpWholeItems(state: LazyListState): NpWholeItems {
    val scope = rememberCoroutineScope()
    return remember(state, scope) {
        object : NpWholeItems(scope) {
            override fun bounds(index: Int): IntRange? =
                state.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == index }
                    ?.let { it.offset..(it.offset + it.size) }

            override val visibleEnd: Int
                get() = state.layoutInfo.run { viewportEndOffset - afterContentPadding }

            override suspend fun scrollBy(pixels: Int) {
                state.animateScrollBy(pixels.toFloat())
            }

            override suspend fun scrollTo(index: Int) = state.animateScrollToItem(index)
        }
    }
}

@Composable
fun rememberNpWholeItems(state: LazyGridState): NpWholeItems {
    val scope = rememberCoroutineScope()
    return remember(state, scope) {
        object : NpWholeItems(scope) {
            override fun bounds(index: Int): IntRange? =
                state.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == index }
                    ?.let { it.offset.y..(it.offset.y + it.size.height) }

            override val visibleEnd: Int
                get() = state.layoutInfo.run { viewportEndOffset - afterContentPadding }

            override suspend fun scrollBy(pixels: Int) {
                state.animateScrollBy(pixels.toFloat())
            }

            override suspend fun scrollTo(index: Int) = state.animateScrollToItem(index)
        }
    }
}

/**
 * The item at [index] of a list of [items]: hidden while cut, shown whole with the item at [top] when
 * it, or anything in it, takes the focus. The check runs when drawing: scrolling recomposes nothing.
 * A title passes its cards as [shownWith]: it is hidden too while they are, never seen alone.
 */
fun Modifier.npWholeItem(
    items: NpWholeItems,
    index: Int,
    top: Int = index,
    shownWith: Int = index,
): Modifier =
    graphicsLayer { alpha = if (items.isCut(index) || items.isCut(shownWith)) 0f else 1f }
        .onFocusChanged { if (it.hasFocus) items.show(index, top) }

/** For a list that scrolls with [npWholeItem]: focus alone never scrolls it. */
@OptIn(ExperimentalFoundationApi::class)
object NpNoFocusScroll : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float = 0f
}
