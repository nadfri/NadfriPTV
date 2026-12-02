package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

/** Spacing of the marks on a poster, in pixels. */
internal class MarkSpacing(
    /** From the top, left and right edges of the poster. */
    val inset: Float,
    /** From the bottom edge, to the tags. */
    val bottom: Float,
    /** Between two chips. */
    val gap: Float,
    val padX: Float,
    val padY: Float,
)

/** A chip and where its text starts inside it. */
internal data class PlacedMark(val chip: Rect, val text: Offset)

/** Where the marks of a poster go, from the sizes of their texts. */
internal class PosterMarksGeometry(
    /** Top right: the rating then the qualities, stacked, all as wide as the widest. */
    val column: List<PlacedMark>,
    /** Bottom left: the tags, side by side. */
    val tags: List<PlacedMark>,
    /** Room the tags take above the bottom edge: what sits over them starts higher. */
    val tagsRoom: Float,
) {
    companion object {
        fun of(
            poster: Size,
            column: List<Size>,
            tags: List<Size>,
            spacing: MarkSpacing,
        ): PosterMarksGeometry {
            val tagsHeight = tags.maxOfOrNull { it.height + 2 * spacing.padY } ?: 0f
            return PosterMarksGeometry(
                column = column(poster, column, spacing),
                tags = tags(poster, tags, spacing, tagsHeight),
                tagsRoom = spacing.bottom + if (tags.isEmpty()) 0f else tagsHeight + spacing.gap,
            )
        }

        private fun column(
            poster: Size,
            texts: List<Size>,
            spacing: MarkSpacing,
        ): List<PlacedMark> {
            val width = (texts.maxOfOrNull { it.width } ?: 0f) + 2 * spacing.padX
            val left = poster.width - spacing.inset - width
            var top = spacing.inset
            return texts.map { text ->
                val chip = Rect(left, top, left + width, top + text.height + 2 * spacing.padY)
                top = chip.bottom + spacing.gap
                PlacedMark(chip, Offset(left + (width - text.width) / 2, chip.top + spacing.padY))
            }
        }

        private fun tags(
            poster: Size,
            texts: List<Size>,
            spacing: MarkSpacing,
            height: Float,
        ): List<PlacedMark> {
            val top = poster.height - spacing.bottom - height
            var left = spacing.inset
            return texts.map { text ->
                val chip = Rect(left, top, left + text.width + 2 * spacing.padX, top + text.height + 2 * spacing.padY)
                left = chip.right + spacing.gap
                PlacedMark(chip, Offset(chip.left + spacing.padX, top + spacing.padY))
            }
        }
    }
}
