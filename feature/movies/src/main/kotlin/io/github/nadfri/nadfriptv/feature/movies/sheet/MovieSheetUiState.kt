package io.github.nadfri.nadfriptv.feature.movies.sheet

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.ui.PosterItem
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerState
import io.github.nadfri.nadfriptv.core.ui.toPoster

/** Where the user stopped: « Arrêté à 47:12 · il reste 1 h 16 ». */
@Immutable
data class MovieResume(val positionMs: Long, val durationMs: Long) {
    /** Null when the duration is unknown: nothing is said about what is left. */
    val remainingMs get() = if (durationMs > 0) (durationMs - positionMs).coerceAtLeast(0) else null
    val progress get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** Fiche film (SPEC-UX screen 07). The provider's sheet arrives after the title, or never (M3U, offline). */
@Immutable
data class MovieSheetUiState(
    val loading: Boolean = true,
    /** First opening: the provider's summary is on its way, its place is held so nothing jumps. */
    val detailsLoading: Boolean = false,
    /** The provider removed the movie since the grid was shown. */
    val missing: Boolean = false,
    val title: String = "",
    val year: Int? = null,
    /** « FR », « 4K »: what the provider wrote around the title, shown as badges. */
    val badges: List<String> = emptyList(),
    val rating: Float? = null,
    val durationMs: Long? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val genre: String? = null,
    val plot: String? = null,
    val director: String? = null,
    val cast: String? = null,
    /** The YouTube id of the trailer, when the provider knows it. */
    val trailerId: String? = null,
    val resume: MovieResume? = null,
    val favorite: Boolean = false,
    /** The player the sheet plays with, and the list of players while it is open. */
    val player: PlayerPickerState = PlayerPickerState(),
    val similar: List<PosterItem> = emptyList(),
)

private const val SECOND_MS = 1_000L

internal fun movieSheetOf(
    movie: Movie?,
    details: MovieDetails?,
    detailsLoading: Boolean,
    position: PlaybackPosition?,
    favorite: Boolean,
    similar: List<Movie>,
): MovieSheetUiState {
    if (movie == null) return MovieSheetUiState(loading = false, missing = true)
    val durationMs =
        details?.durationSeconds?.takeIf { it > 0 }?.let { it * SECOND_MS } ?: position?.durationMs?.takeIf { it > 0 }
    val name = ProviderTitle.parse(movie.name, movie.year)
    return MovieSheetUiState(
        loading = false,
        detailsLoading = detailsLoading && details == null,
        title = name.title,
        year = name.year,
        badges = name.badges,
        rating = movie.rating?.takeIf { it > 0f },
        durationMs = durationMs,
        posterUrl = movie.posterUrl,
        backdropUrl = details?.backdropUrl,
        genre = details?.genre?.takeIf { it.isNotBlank() },
        plot = details?.plot?.takeIf { it.isNotBlank() },
        director = details?.director?.takeIf { it.isNotBlank() },
        cast = details?.cast?.takeIf { it.isNotBlank() },
        trailerId = details?.trailerYoutubeId?.takeIf { it.isNotBlank() },
        // A player that gives no duration (VLC) leaves it unknown: the sheet's own is used then.
        resume =
            ResumeRules.resumeAt(position)?.let {
                MovieResume(it, position?.durationMs?.takeIf { known -> known > 0 } ?: durationMs ?: 0)
            },
        favorite = favorite,
        similar = similar.map { it.toPoster() },
    )
}
