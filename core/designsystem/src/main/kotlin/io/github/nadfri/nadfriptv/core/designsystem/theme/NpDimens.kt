package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Spacing, sizes and shapes from the mockup (px / 2 = dp). */
object NpDimens {
    /** TV overscan safe area: 96 × 54 px. */
    val SafeHorizontal = 48.dp
    val SafeVertical = 27.dp

    val SpaceXs = 4.dp
    val SpaceS = 8.dp
    val SpaceM = 12.dp
    val SpaceL = 16.dp
    val SpaceXl = 24.dp
    val SpaceXxl = 32.dp

    val FocusRingWidth = 2.dp
    val FocusRingGap = 2.dp
    const val FOCUS_SCALE = 1.06f

    /** Posters grow less than buttons: a big element moving a lot is what makes a grid feel jumpy. */
    const val CARD_FOCUS_SCALE = 1.05f

    /** Room kept around lists and grids for the ring and the scale of a focused item at their edge. */
    val FocusRoom = 12.dp

    val ButtonHeight = 40.dp
    val RowHeight = 40.dp
    val ChannelRowHeight = 48.dp
    val PosterWidth = 120.dp

    /** Category column of live TV, the guide, films and series: most names fit on one line. */
    val CategoryColumnWidth = 200.dp
    val PosterHeight = 180.dp
    val WideCardWidth = 208.dp
    val WideCardHeight = 117.dp

    /** The rail shows its icons beside the content and opens over it, labels included. */
    val NavRailCollapsed = 52.dp
    val NavRailExpanded = 150.dp
    val NavItemHeight = 32.dp
    val IconSize = 16.dp

    val SmallShape = RoundedCornerShape(6.dp)
    val MediumShape = RoundedCornerShape(9.dp)
    val LargeShape = RoundedCornerShape(12.dp)
    val PillShape = RoundedCornerShape(percent = 50)
}
