package io.github.nadfri.nadfriptv.core.ui

import androidx.compose.runtime.Immutable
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
)

/** Films or Séries grid (SPEC-UX screens 06): the posters themselves are paged apart. */
@Immutable
data class VodGridUiState(
    val categories: List<GridCategory> = emptyList(),
    val selectedCategory: String? = null,
    val selectedName: String? = null,
    /** Titles in the selected category, for « Thriller · 412 films ». */
    val count: Int = 0,
    val sort: VodSort = VodSort.NEWEST,
    val loading: Boolean = true,
    /** Titles the user keeps in Favoris: their poster wears a heart. */
    val favoriteIds: Set<Long> = emptySet(),
)

fun Movie.toPoster() = PosterItem(id, ProviderTitle.card(name), posterUrl, rating?.takeIf { it > 0f }, year)

fun Series.toPoster() = PosterItem(id, ProviderTitle.card(name), posterUrl, rating?.takeIf { it > 0f }, year)
