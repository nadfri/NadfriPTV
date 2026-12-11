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

    /** The ring marks focused pictures only (posters, stills); controls show focus by their fill. */
    val FocusRingWidth = 3.dp

    /** Room kept around lists and grids for the ring and the scale of a focused item at their edge. */
    val FocusRoom = 12.dp

    val ButtonHeight = 40.dp
    val RowHeight = 40.dp

    /** Icon before the name of a column row (Rechercher, Favoris, Mettre à jour…). */
    val RowIconSize = 16.dp
    val ChannelRowHeight = 48.dp
    val PosterWidth = 120.dp

    /** Category column of live TV, the guide, films and series: most names fit on one line. */
    val CategoryColumnWidth = 190.dp
    val PosterHeight = 180.dp
    val WideCardWidth = 208.dp
    val WideCardHeight = 117.dp

    /** The rail shows its icons beside the content and opens over it, labels included. */
    val NavRailCollapsed = 52.dp
    val NavRailExpanded = 150.dp
    val NavItemHeight = 32.dp
    val IconSize = 16.dp

    val SmallRadius = 6.dp
    val MediumRadius = 9.dp
    val LargeRadius = 12.dp
    val SmallShape = RoundedCornerShape(SmallRadius)
    val MediumShape = RoundedCornerShape(MediumRadius)
    val LargeShape = RoundedCornerShape(LargeRadius)

    /** Buttons, icon buttons and the player bar: a rounded rectangle, not a pill. */
    val ControlShape = RoundedCornerShape(12.dp)

    /** Tabs: the outer radius is the inner one plus the 4 dp padding, so the corners stay parallel. */
    val TabsShape = RoundedCornerShape(14.dp)
    val TabShape = RoundedCornerShape(10.dp)

    /** Posters and stills, and the radius their focus ring follows. */
    val CardRadius = LargeRadius
    val CardShape = LargeShape

    /** Small badges on posters and the switch track only. */
    val PillShape = RoundedCornerShape(percent = 50)
}
