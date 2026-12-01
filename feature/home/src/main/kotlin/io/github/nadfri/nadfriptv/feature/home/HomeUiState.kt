package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.data.repository.HomeContent
import io.github.nadfri.nadfriptv.core.domain.browse.HomeRows
import io.github.nadfri.nadfriptv.core.domain.browse.Title
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.HistoryEntry

/** What a card of the Home screen opens. */
@Immutable
sealed interface HomeTarget {
    data class Movie(val id: Long) : HomeTarget

    data class Series(val id: Long) : HomeTarget

    data class Episode(val seriesId: Long, val episodeId: Long) : HomeTarget
}

/** A movie or an episode the user started: the hero, then the « Continuer à regarder » row. */
@Immutable
data class ResumeCard(
    val target: HomeTarget,
    val title: String,
    /** Season and episode numbers and the episode title; null for a movie. */
    val episode: EpisodeLabel?,
    val posterUrl: String?,
    val rating: Float?,
    val progress: Float,
    val remainingMs: Long,
    val watchedAt: Long,
    /** What came out since, for an episode of a followed series (SPEC-UX § 4). */
    val newEpisodes: NewEpisodesBadge? = null,
)

@Immutable
data class EpisodeLabel(val season: Int, val number: Int, val title: String)

@Immutable
data class PosterCard(val target: HomeTarget, val title: String, val posterUrl: String?, val rating: Float?)

@Immutable
data class HomeUiState(
    val loading: Boolean = true,
    /** When the catalogue was last updated; null before the first sync ends. */
    val lastSyncAt: Long? = null,
    /** Time the state was built, for « il y a 3 h ». */
    val now: Long = 0,
    val updating: Boolean = false,
    val updateFailed: Boolean = false,
    val resume: List<ResumeCard> = emptyList(),
    val newest: List<PosterCard> = emptyList(),
    val topRated: List<PosterCard> = emptyList(),
) {
    val isEmpty: Boolean get() = !loading && resume.isEmpty() && newest.isEmpty() && topRated.isEmpty()
}

/** Cards per row: five posters fill the width left by the open rail, so no row ever scrolls sideways. */
internal const val ROW_SIZE = 5

/** The hero, then one full row. */
internal const val RESUME_SIZE = ROW_SIZE + 1

internal fun HomeContent.toCards(
    newEpisodes: Map<Long, NewEpisodes> = emptyMap(),
): Triple<List<ResumeCard>, List<PosterCard>, List<PosterCard>> =
    Triple(
        HomeRows.resume(history, RESUME_SIZE).mapNotNull { it.toResumeCard(newEpisodes) },
        HomeRows.newest(newMovies, newSeries, ROW_SIZE).map { it.toPosterCard() },
        HomeRows.topRated(topMovies, topSeries, ROW_SIZE).map { it.toPosterCard() },
    )

private fun HistoryEntry.toResumeCard(newEpisodes: Map<Long, NewEpisodes>): ResumeCard? {
    val progress = ResumeRules.progress(position) ?: return null
    val remaining = (position.durationMs - position.positionMs).coerceAtLeast(0)
    return when (this) {
        is HistoryEntry.MovieEntry ->
            ResumeCard(
                HomeTarget.Movie(movie.id),
                ProviderTitle.card(movie.name),
                episode = null,
                movie.posterUrl,
                movie.rating,
                progress,
                remaining,
                position.updatedAt,
            )
        is HistoryEntry.EpisodeEntry ->
            ResumeCard(
                HomeTarget.Episode(series.id, episode.id),
                ProviderTitle.card(series.name),
                EpisodeLabel(episode.season, episode.number, ProviderTitle.episode(episode.title)),
                series.posterUrl,
                series.rating,
                progress,
                remaining,
                position.updatedAt,
                newEpisodes[series.id]?.badge,
            )
    }
}

private fun Title.toPosterCard(): PosterCard {
    val target =
        when (this) {
            is Title.OfMovie -> HomeTarget.Movie(id)
            is Title.OfSeries -> HomeTarget.Series(id)
        }
    return PosterCard(target, ProviderTitle.card(name), posterUrl, rating?.takeIf { it > 0f })
}
