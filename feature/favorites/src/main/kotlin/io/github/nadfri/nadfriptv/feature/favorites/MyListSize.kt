package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import io.github.nadfri.nadfriptv.core.designsystem.component.rememberNpCardTextsHeight
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpLineHeight
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.npPosterWidth
import io.github.nadfri.nadfriptv.core.ui.WholeRows

/** The posters of Favoris and the width of the [COLUMNS] cards they make side by side. */
@Immutable
internal data class MyListSize(val posterHeight: Dp, val gridWidth: Dp)

/**
 * Posters just small enough for both sections, each a title and a row of cards, to fit under the tabs
 * whole, and for [COLUMNS] of them to fit side by side; full size when they fit already.
 */
@Composable
internal fun rememberMyListSize(constraints: Constraints): MyListSize {
    val density = LocalDensity.current
    val texts = rememberNpCardTextsHeight()
    val title = rememberNpLineHeight(MaterialTheme.typography.headlineSmall)
    return remember(constraints.maxWidth, constraints.maxHeight, texts, title, density) {
        with(density) {
            val spacing = RowSpacing.roundToPx()
            val available =
                if (constraints.hasBoundedHeight) {
                    constraints.maxHeight - (NpDimens.FocusRoom + NpDimens.SafeVertical).roundToPx()
                } else {
                    Int.MAX_VALUE / 2
                }
            // Each row carries the title of its section above it.
            val rows = WholeRows.fit(available, texts + title + spacing, spacing, NpDimens.PosterHeight.roundToPx())
            val byWidth =
                if (constraints.hasBoundedWidth) {
                    val card = (constraints.maxWidth.toDp() - CardGap * (COLUMNS - 1)) / COLUMNS
                    NpDimens.PosterHeight * (card / NpDimens.PosterWidth)
                } else {
                    NpDimens.PosterHeight
                }
            val poster = minOf(rows.posterPx.toDp(), byWidth)
            MyListSize(poster, npPosterWidth(poster) * COLUMNS + CardGap * (COLUMNS - 1))
        }
    }
}

/** Posters a row, as on Home: the columns of both screens line up. */
internal const val COLUMNS = 7

internal val CardGap = NpDimens.SpaceL

internal val RowSpacing = NpDimens.SpaceL
