package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Immutable

/**
 * How a poster grid fills its height with whole rows only, so no card is ever cut at the bottom:
 * [rows] cards of [cardPx] high, [gridPx] in all. The posters shrink a little ([posterPx]) when fewer
 * than [MIN_ROWS] rows would fit at their full size; they never grow past it.
 */
@Immutable
data class WholeRows(
    val rows: Int,
    val cardPx: Int,
    val posterPx: Int,
    val gridPx: Int,
) {
    companion object {
        /**
         * @param availablePx height the grid may take.
         * @param textsPx height of a row besides its poster: the card's texts, and a title above when there is one.
         * @param spacingPx space between two rows.
         * @param posterPx full height of a poster.
         */
        fun fit(
            availablePx: Int,
            textsPx: Int,
            spacingPx: Int,
            posterPx: Int,
        ): WholeRows {
            val fullCard = posterPx + textsPx
            val rows = maxOf(MIN_ROWS, (availablePx + spacingPx) / (fullCard + spacingPx))
            val card = minOf(fullCard, (availablePx - (rows - 1) * spacingPx) / rows)
            val poster = (card - textsPx).coerceAtLeast(1)
            val cardPx = poster + textsPx
            return WholeRows(rows, cardPx, poster, rows * cardPx + (rows - 1) * spacingPx)
        }

        /** Two rows at least: one alone would make the grid a carousel going down. */
        const val MIN_ROWS = 2
    }
}
