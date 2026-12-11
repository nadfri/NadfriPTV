package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMark
import io.github.nadfri.nadfriptv.core.designsystem.text.rememberNpRatingFormat
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.Quality

/** What a provider's name announces besides the title: « 4K », « EN ». */
@Immutable
data class NameMarks(
    val qualities: List<String> = emptyList(),
    val language: String? = null,
) {
    companion object {
        /** « EN ★ The Bear [4K] » → 4K and EN. */
        fun of(name: String): NameMarks {
            val parts = ProviderTitle.parse(name)
            return NameMarks(listOfNotNull(parts.quality?.let(ProviderTitle::label)), parts.language)
        }
    }
}

/** The marks a poster wears, the same on every screen: rating, qualities under it, language and seasons. */
@Immutable
data class CardMarks(
    val rating: String?,
    val qualities: List<NpMark>,
    val tags: List<String>,
)

internal fun PosterTexts.cardMarks(
    rating: String?,
    marks: NameMarks,
    seasonCount: Int?,
) = CardMarks(
    // A placeholder when the provider gives no rating, so the quality under it never moves up.
    rating = rating ?: noRating.takeIf { marks.qualities.isNotEmpty() },
    qualities = marks.qualities.map { NpMark(it, highlighted = it == HIGHLIGHTED_QUALITY) },
    tags = tags(marks.language, seasonCount),
)

/** The marks of one poster: Home, Favoris and the sheets show them as the Films and Séries grids do. */
@Composable
fun rememberCardMarks(
    rating: Float?,
    marks: NameMarks,
    seasonCount: Int? = null,
): CardMarks {
    val texts = rememberPosterTexts()
    val ratings = rememberNpRatingFormat()
    return remember(rating, marks, seasonCount, texts, ratings) {
        texts.cardMarks(rating?.takeIf { it > 0f }?.let(ratings::format), marks, seasonCount)
    }
}

private val HIGHLIGHTED_QUALITY = ProviderTitle.label(Quality.UHD)
