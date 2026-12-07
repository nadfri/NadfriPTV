package io.github.nadfri.nadfriptv.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp

/**
 * Height of the posters on a screen. A screen lowers it so that its rows fit the height of the TV whole,
 * never cut at the bottom; the cards keep their 2:3 shape (see [npPosterWidth]).
 */
val LocalNpPosterHeight = staticCompositionLocalOf { NpDimens.PosterHeight }

/** Width of a poster [height] high, in the 2:3 shape of [NpDimens.PosterWidth] × [NpDimens.PosterHeight]. */
fun npPosterWidth(height: Dp): Dp = NpDimens.PosterWidth * (height / NpDimens.PosterHeight)
