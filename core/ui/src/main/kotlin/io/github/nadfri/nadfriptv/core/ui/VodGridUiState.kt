package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.browse.BrowseCategory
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
) {
    val marks: NameMarks get() = NameMarks(qualities, language)
}

/** Films or Séries grid (SPEC-UX screens 06): the posters themselves are paged apart. */
@Immutable
data class VodGridUiState(
    val categories: List<GridCategory> = emptyList(),
    /** No title of this kind in the playlist: Favoris, Vus récemment and Nouveautés are listed all the same. */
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
    val badges: TitleBadges = TitleBadges(),
    /** The « Mettre à jour » row: films or series alone. */
    val update: PageUpdate = PageUpdate.Idle(lastSyncAt = null, now = 0),
) {
    /** Favoris is open: empty, it says « no favourite » rather than « nothing in this category ». */
    val favoritesSelected: Boolean get() = selectedCategory == BrowseCategory.Favorites.key

    /** Vus récemment is open: empty, it says « nothing watched yet ». */
    val recentSelected: Boolean get() = selectedCategory == BrowseCategory.Recent.key
}

fun Movie.toPoster() = poster(id, name, posterUrl, rating, year)

fun Series.toPoster() = poster(id, name, posterUrl, rating, year)

private fun poster(id: Long, name: String, posterUrl: String?, rating: Float?, year: Int?): PosterItem {
    val parts = ProviderTitle.parse(name, knownYear = year)
    return PosterItem(
        id = id,
        title = parts.title,
        posterUrl = posterUrl,
        rating = rating?.takeIf { it > 0f },
        year = parts.year,
        qualities = listOfNotNull(parts.quality?.let(ProviderTitle::label)),
        language = parts.language,
    )
}
