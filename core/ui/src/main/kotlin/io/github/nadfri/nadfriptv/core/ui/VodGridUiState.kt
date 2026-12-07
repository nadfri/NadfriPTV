package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.title.NewTitle
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.VodSort

/** One entry of the category column. */
@Immutable
data class GridCategory(val key: String, val name: String)

/** One poster of the grid. [rating] is null when the provider gives none (no badge then). */
@Immutable
data class PosterItem(
    val id: Long,
    val title: String,
    val posterUrl: String?,
    val rating: Float?,
    val year: Int?,
    /** « 4K », « FHD »…: the qualities the provider's name announces, under the rating. */
    val qualities: List<String> = emptyList(),
    /** « EN »: the language the provider's name announces, or null. */
    val language: String? = null,
    /** A film added or a series updated this week. */
    val isNew: Boolean = false,
)

/** Films or Séries grid (SPEC-UX screens 06): the posters themselves are paged apart. */
@Immutable
data class VodGridUiState(
    val categories: List<GridCategory> = emptyList(),
    /** No title of this kind in the playlist: « Nouveautés » and « Favoris » are listed all the same. */
    val catalogEmpty: Boolean = true,
    val selectedCategory: String? = null,
    val selectedName: String? = null,
    /** Titles in the selected category, for « Thriller · 412 films ». */
    val count: Int = 0,
    val sort: VodSort = VodSort.NEWEST,
    val loading: Boolean = true,
    /** Titles the user keeps in Favoris: their poster wears a heart. */
    val favoriteIds: Set<Long> = emptySet(),
    /** Seasons of the series whose sheet was opened, by id: the others show none. */
    val seasonCounts: Map<Long, Int> = emptyMap(),
    /** How far each started film was watched (0–1), by film id, for the bar under its poster. */
    val progress: Map<Long, Float> = emptyMap(),
    val seriesBadges: SeriesPosterBadges = SeriesPosterBadges(),
)

/** [now] tells a film added this week; without it, none is new (« Dans la même veine »). */
fun Movie.toPoster(now: Long? = null) =
    poster(id, name, posterUrl, rating, year, isNew = now != null && NewTitle.isNew(addedAt, now))

fun Series.toPoster(now: Long? = null) =
    poster(id, name, posterUrl, rating, year, isNew = now != null && isRecentlyUpdated(now))

fun Series.isRecentlyUpdated(now: Long): Boolean = NewTitle.isNew(lastModifiedAt, now)

@Suppress("LongParameterList")
private fun poster(id: Long, name: String, posterUrl: String?, rating: Float?, year: Int?, isNew: Boolean): PosterItem {
    val parts = ProviderTitle.parse(name, knownYear = year)
    return PosterItem(
        id = id,
        title = parts.title,
        posterUrl = posterUrl,
        rating = rating?.takeIf { it > 0f },
        year = parts.year,
        qualities = listOfNotNull(parts.quality?.let(ProviderTitle::label)),
        language = parts.language,
        isNew = isNew,
    )
}
