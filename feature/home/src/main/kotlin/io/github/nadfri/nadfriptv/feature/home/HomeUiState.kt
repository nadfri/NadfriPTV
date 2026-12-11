package io.github.nadfri.nadfriptv.feature.home

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.data.repository.HomeContent
import io.github.nadfri.nadfriptv.core.data.repository.NewTitleIds
import io.github.nadfri.nadfriptv.core.data.repository.SeriesNews
import io.github.nadfri.nadfriptv.core.domain.browse.HomeRows
import io.github.nadfri.nadfriptv.core.domain.browse.Title
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.model.TitleRanking
import io.github.nadfri.nadfriptv.core.ui.NameMarks
import io.github.nadfri.nadfriptv.core.ui.TitleBadges
import java.util.TimeZone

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
    val marks: NameMarks = NameMarks(),
)

@Immutable
data class EpisodeLabel(val season: Int, val number: Int, val title: String)

/** A followed series with new episodes (SPEC-UX § 4): OK opens its sheet. */
@Immutable
data class NewEpisodesCard(
    val seriesId: Long,
    val title: String,
    val posterUrl: String?,
    val rating: Float?,
    val badge: NewEpisodesBadge,
    /** The first new episode, the one to watch: « S3 É1 à voir ». */
    val nextSeason: Int,
    val nextNumber: Int,
    val marks: NameMarks = NameMarks(),
)

@Immutable
data class PosterCard(
    val target: HomeTarget,
    val title: String,
    val posterUrl: String?,
    val rating: Float?,
    val newEpisodes: NewEpisodesBadge? = null,
    val isNew: Boolean = false,
    /** Quality and language the provider's name announces, as on the Films and Séries grids. */
    val marks: NameMarks = NameMarks(),
)

@Immutable
data class HomeUiState(
    val loading: Boolean = true,
    val update: UpdateState = UpdateState.Idle(lastSyncAt = null),
    /** Time the state was built, for « il y a 3 h ». */
    val now: Long = 0,
    val resume: List<ResumeCard> = emptyList(),
    /** Followed series with something new, except those already in « Continuer à regarder ». */
    val newEpisodes: List<NewEpisodesCard> = emptyList(),
    /** New and best rated series, then the same for films: never empty rows. */
    val titleRows: List<TitleRow> = emptyList(),
) {
    val isEmpty: Boolean
        get() = !loading && resume.isEmpty() && newEpisodes.isEmpty() && titleRows.isEmpty()
}

/**
 * A Home row of one kind of title in one [ranking]: « Nouvelles séries », « Films les mieux notés »…
 * Its « Voir tout » card piles the posters of the [next] titles and says how many the full list holds.
 */
@Immutable
data class TitleRow(
    val ranking: TitleRanking,
    val type: ContentType,
    val cards: List<PosterCard>,
    val next: List<String?> = emptyList(),
    val total: Int = 0,
) {
    val key: String get() = "${type.name}-${ranking.name}"
}

/** Cards per row: with « Voir tout », [COLUMNS] posters fill the width, so no row ever scrolls sideways. */
internal const val ROW_SIZE = 6

/** Columns of cards on Home: a row of titles and its « Voir tout ». */
internal const val COLUMNS = ROW_SIZE + 1

/** The width of the last thing watched, in columns: its poster, its text and its two buttons. */
internal const val HERO_COLUMNS = 4

/** The last thing watched, then the others started on the columns left beside it. */
internal const val RESUME_SIZE = 1 + COLUMNS - HERO_COLUMNS

/** Home's cards: « Continuer à regarder », then the [TitleRow]s. « Les mieux notés » changes at local midnight. */
internal fun HomeContent.toCards(
    newEpisodes: Map<Long, NewEpisodes>,
    followed: Set<Long>,
    newTitles: NewTitleIds,
    now: Long,
): Pair<List<ResumeCard>, List<TitleRow>> {
    val seriesBadges = TitleBadges(newTitles.series, followed, newEpisodes.mapValues { it.value.badge })
    val movieBadges = TitleBadges(newTitles.movies)
    val day = localDay(now)

    fun row(
        ranking: TitleRanking,
        type: ContentType,
        titles: List<Title>,
        ranked: List<Title>,
        total: Int,
    ): TitleRow {
        val badges = if (type == ContentType.SERIES) seriesBadges else movieBadges
        val next = HomeRows.next(titles, ranked).map { it.posterUrl }
        // « Voir tout » of new titles lists only the newest ones, not the whole catalogue.
        val listed = if (ranking == TitleRanking.NEWEST) minOf(total, HomeRows.NEWEST_LIMIT) else total
        return TitleRow(ranking, type, titles.map { it.toPosterCard(badges) }, next, listed)
    }
    val newSeriesRanked = HomeRows.newest(emptyList(), newSeries, ROW_SIZE + HomeRows.PEEK)
    val newMoviesRanked = HomeRows.newest(newMovies, emptyList(), ROW_SIZE + HomeRows.PEEK)
    val topSeriesRanked = HomeRows.topRated(emptyList(), topSeries, HomeRows.TOP_POOL)
    val topMoviesRanked = HomeRows.topRated(topMovies, emptyList(), HomeRows.TOP_POOL)
    val rows =
        listOf(
            row(
                TitleRanking.NEWEST,
                ContentType.SERIES,
                newSeriesRanked.take(ROW_SIZE),
                newSeriesRanked,
                seeAll.series,
            ),
            row(
                TitleRanking.TOP_RATED,
                ContentType.SERIES,
                HomeRows.topRatedOfTheDay(emptyList(), topSeries, ROW_SIZE, day),
                topSeriesRanked,
                seeAll.ratedSeries,
            ),
            row(TitleRanking.NEWEST, ContentType.MOVIE, newMoviesRanked.take(ROW_SIZE), newMoviesRanked, seeAll.movies),
            row(
                TitleRanking.TOP_RATED,
                ContentType.MOVIE,
                HomeRows.topRatedOfTheDay(topMovies, emptyList(), ROW_SIZE, day),
                topMoviesRanked,
                seeAll.ratedMovies,
            ),
        ).filter { it.cards.isNotEmpty() }
    return HomeRows.resume(history, RESUME_SIZE).mapNotNull { it.toResumeCard(newEpisodes) } to rows
}

/** The local day of [now], counted from 1970, for the draw of the day. */
internal fun localDay(now: Long, zone: TimeZone = TimeZone.getDefault()): Long =
    Math.floorDiv(now + zone.getOffset(now), DAY_MS)

private const val DAY_MS = 86_400_000L

/** The « Nouveaux épisodes » row: series not already resumed above it, the latest found first. */
internal fun newEpisodesCards(
    news: List<SeriesNews>,
    resume: List<ResumeCard>,
): List<NewEpisodesCard> {
    val resumed = resume.mapNotNull { (it.target as? HomeTarget.Episode)?.seriesId }.toSet()
    return news
        .filter { it.series.id !in resumed }
        .take(ROW_SIZE)
        .map { (series, fresh) ->
            val next = fresh.episodes.min()
            NewEpisodesCard(
                series.id,
                ProviderTitle.card(series.name),
                series.posterUrl,
                series.rating?.takeIf { it > 0f },
                fresh.badge,
                next.season,
                next.number,
                NameMarks.of(series.name),
            )
        }
}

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
                marks = NameMarks.of(movie.name),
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
                NameMarks.of(series.name),
            )
    }
}

private fun Title.toPosterCard(badges: TitleBadges): PosterCard {
    val target =
        when (this) {
            is Title.OfMovie -> HomeTarget.Movie(id)
            is Title.OfSeries -> HomeTarget.Series(id)
        }
    return PosterCard(
        target,
        ProviderTitle.card(name),
        posterUrl,
        rating?.takeIf { it > 0f },
        newEpisodes = badges.episodesFor(id),
        isNew = badges.isNew(id),
        marks = NameMarks.of(name),
    )
}
