package io.github.nadfri.nadfriptv.feature.series.sheet

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.domain.episodes.SeriesProgress
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.SeriesDetails
import io.github.nadfri.nadfriptv.core.ui.player.PlayerPickerState

/** A season in the left column: « Saison 2 », its number of episodes and a dot when some are new. */
@Immutable
data class SeasonItem(val number: Int, val episodeCount: Int, val hasNew: Boolean = false)

/** One episode of the selected season, with where the user stands in it. */
@Immutable
data class EpisodeItem(
    val id: Long,
    val number: Int,
    val title: String,
    val durationMs: Long?,
    /** Fill of the progress bar while the episode is under way. */
    val progress: Float?,
    val remainingMs: Long?,
    val watched: Boolean,
    val plot: String? = null,
    val imageUrl: String? = null,
)

/** What the main button plays: « Reprendre S2 · É4 », « Regarder S2 · É5 » or « Regarder ». */
@Immutable
data class SeriesPlay(
    val episodeId: Long,
    val season: Int,
    val number: Int,
    val resumable: Boolean,
    val started: Boolean,
)

/** Fiche série (SPEC-UX screen 08). Episodes come from the provider the first time the sheet opens. */
@Immutable
data class SeriesSheetUiState(
    val loading: Boolean = true,
    /** First opening: the provider's summary is on its way, its place is held so nothing jumps. */
    val detailsLoading: Boolean = false,
    val missing: Boolean = false,
    val title: String = "",
    val year: Int? = null,
    /** « FR », « 4K »: what the provider wrote around the title, shown as badges. */
    val badges: List<String> = emptyList(),
    val rating: Float? = null,
    val backdropUrl: String? = null,
    val genre: String? = null,
    val plot: String? = null,
    val director: String? = null,
    val cast: String? = null,
    /** The YouTube id of the trailer, when the provider knows it. */
    val trailerId: String? = null,
    val seasons: List<SeasonItem> = emptyList(),
    val selectedSeason: Int? = null,
    val episodes: List<EpisodeItem> = emptyList(),
    /** True while the provider is asked for the episodes and none are known yet. */
    val episodesLoading: Boolean = false,
    val play: SeriesPlay? = null,
    val favorite: Boolean = false,
    /** The player the sheet plays with, and the list of players while it is open. */
    val player: PlayerPickerState = PlayerPickerState(),
    /** What came out since the user last looked (SPEC-UX § 4), next to the actions. */
    val newEpisodes: NewEpisodesBadge? = null,
)

/** Everything the sheet is made of, as the repositories give it. */
internal data class SeriesSheetInput(
    val series: Series?,
    val details: SeriesDetails?,
    val refreshing: Boolean,
    val episodes: List<Episode>,
    val positions: List<PlaybackPosition>,
    val favorite: Boolean,
    val chosenSeason: Int?,
    val newEpisodes: NewEpisodes? = null,
)

internal fun seriesSheetOf(input: SeriesSheetInput): SeriesSheetUiState {
    val series = input.series ?: return SeriesSheetUiState(loading = false, missing = true)
    val resume = SeriesProgress.resume(input.episodes, input.positions)
    val seasons = seasonsOf(input.episodes, input.newEpisodes)
    val selected =
        input.chosenSeason?.takeIf { chosen -> seasons.any { it.number == chosen } }
            // The season with the dot: what the badge that led here announced.
            ?: input.newEpisodes
                ?.episodes
                ?.minOrNull()
                ?.season
            ?: resume?.episode?.season
            ?: seasons.firstOrNull()?.number
    val details = input.details
    val name = ProviderTitle.parse(series.name, series.year)
    return SeriesSheetUiState(
        loading = false,
        title = name.title,
        year = name.year,
        badges = name.badges,
        rating = series.rating?.takeIf { it > 0f },
        backdropUrl = details?.backdropUrl,
        genre = details?.genre?.takeIf { it.isNotBlank() },
        plot = details?.plot?.takeIf { it.isNotBlank() },
        director = details?.director?.takeIf { it.isNotBlank() },
        cast = details?.cast?.takeIf { it.isNotBlank() },
        trailerId = details?.trailerYoutubeId?.takeIf { it.isNotBlank() },
        seasons = seasons,
        selectedSeason = selected,
        episodes = episodesOf(input.episodes.filter { it.season == selected }, input.positions),
        episodesLoading = input.refreshing && input.episodes.isEmpty(),
        detailsLoading = input.refreshing && details == null,
        play =
            resume?.let {
                SeriesPlay(it.episode.id, it.episode.season, it.episode.number, it.resumeAtMs != null, it.started)
            },
        favorite = input.favorite,
        newEpisodes = input.newEpisodes?.badge,
    )
}

/** The seasons in order, dotted when they hold a new episode. */
private fun seasonsOf(
    episodes: List<Episode>,
    newEpisodes: NewEpisodes?,
): List<SeasonItem> {
    val newSeasons = newEpisodes?.episodes.orEmpty().mapTo(mutableSetOf()) { it.season }
    return episodes
        .groupingBy { it.season }
        .eachCount()
        .toSortedMap()
        .map { (number, count) -> SeasonItem(number, count, number in newSeasons) }
}

private fun episodesOf(
    episodes: List<Episode>,
    positions: List<PlaybackPosition>,
): List<EpisodeItem> {
    val byEpisode = positions.associateBy { it.contentId }
    return episodes.sortedWith(compareBy({ it.number }, { it.id })).map { episode ->
        val position = byEpisode[episode.id]
        val durationMs =
            episode.durationSeconds?.takeIf { it > 0 }?.let { it * SECOND_MS }
                ?: position?.durationMs?.takeIf { it > 0 }
        EpisodeItem(
            id = episode.id,
            number = episode.number,
            title = ProviderTitle.episode(episode.title),
            durationMs = durationMs,
            progress = ResumeRules.progress(position),
            remainingMs = position?.let { remaining(it) },
            watched = position != null && ResumeRules.isWatched(position),
            plot = episode.plot?.takeIf { it.isNotBlank() },
            imageUrl = episode.imageUrl,
        )
    }
}

/** Time left in an episode under way, or null when it is not. */
private fun remaining(position: PlaybackPosition): Long? =
    ResumeRules.resumeAt(position)?.let { (position.durationMs - it).coerceAtLeast(0) }

private const val SECOND_MS = 1_000L
