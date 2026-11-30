package io.github.nadfri.nadfriptv.core.designsystem.focus

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens

/**
 * Lists and grids clip what they draw to their bounds, so the focus ring and the focus scale of an
 * item at an edge were cut. This widens the list by [room] on every side while keeping the space
 * it takes in the layout: pair it with [npFocusRoomPadding] as `contentPadding`, and the items stay
 * exactly where they were, with room to grow. Put it last in the chain, after the size modifiers
 * (`Modifier.weight(1f).npFocusRoom()`), so the list keeps the size it is given.
 */
fun Modifier.npFocusRoom(room: Dp = NpDimens.FocusRoom): Modifier =
    layout { measurable, constraints ->
        val extra = room.roundToPx()
        val placeable = measurable.measure(constraints.grownBy(extra * 2))
        layout(
            (placeable.width - extra * 2).coerceAtLeast(constraints.minWidth),
            (placeable.height - extra * 2).coerceAtLeast(constraints.minHeight),
        ) { placeable.place(-extra, -extra) }
    }

/** The `contentPadding` that goes with [npFocusRoom], plus any padding the list had before. */
fun npFocusRoomPadding(
    start: Dp = 0.dp,
    top: Dp = 0.dp,
    end: Dp = 0.dp,
    bottom: Dp = 0.dp,
    room: Dp = NpDimens.FocusRoom,
): PaddingValues = PaddingValues(start = start + room, top = top + room, end = end + room, bottom = bottom + room)

private fun Constraints.grownBy(amount: Int): Constraints =
    Constraints(
        minWidth = minWidth + amount,
        maxWidth = if (hasBoundedWidth) maxWidth + amount else Constraints.Infinity,
        minHeight = minHeight + amount,
        maxHeight = if (hasBoundedHeight) maxHeight + amount else Constraints.Infinity,
    )
