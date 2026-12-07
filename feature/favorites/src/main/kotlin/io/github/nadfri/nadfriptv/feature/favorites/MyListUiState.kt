package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.data.repository.SeriesNews
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.domain.history.MyListHistory
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.HistoryEntry

/** The filter tabs of Favoris, in their order on screen; [NEW_EPISODES] only while there is something new. */
enum class MyListFilter { ALL, NEW_EPISODES, CHANNELS, MOVIES, SERIES }

/** Where a line of Favoris leads. */
@Immutable
sealed interface MyListTarget {
    data class Movie(val id: Long) : MyListTarget

    data class Series(val id: Long) : MyListTarget

    data class Channel(val id: Long) : MyListTarget
}

/** A kept title or channel. */
@Immutable
data class FavoriteItem(
    val target: MyListTarget,
    val title: String,
    val imageUrl: String?,
    val rating: Float?,
    /** What came out since, for a kept series (SPEC-UX § 4). */
    val newEpisodes: NewEpisodesBadge? = null,
    /** The first new episode (season, number), shown under the title in « Nouveaux épisodes ». */
    val next: Pair<Int, Int>? = null,
)

/** A movie or a series the user played: where they stand in it. */
@Immutable
data class HistoryItem(
    val target: MyListTarget,
    val title: String,
    /** Season and episode for a series, null for a movie. */
    val episode: Pair<Int, Int>?,
    val imageUrl: String?,
    val progress: Float?,
    val resumeAtMs: Long?,
    /** What is left to watch, or null when the provider gave no duration. */
    val remainingMs: Long?,
    val watched: Boolean,
)

/** Favoris (SPEC-UX screen 14): favourites, then the history, filtered by type. */
@Immutable
data class MyListUiState(
    val loading: Boolean = true,
    val filter: MyListFilter = MyListFilter.ALL,
    /** Followed series with something new: the « Nouveaux épisodes · 3 » tab shows when there is one. */
    val newEpisodesCount: Int = 0,
    val favorites: List<FavoriteItem> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
)

internal const val HISTORY_SIZE = 30

internal fun myListOf(
    favorites: Favorites,
    history: List<HistoryEntry>,
    chosen: MyListFilter,
    news: List<SeriesNews> = emptyList(),
): MyListUiState {
    // The tab leaves once its last series was launched: back to everything.
    val filter = if (chosen == MyListFilter.NEW_EPISODES && news.isEmpty()) MyListFilter.ALL else chosen
    if (filter == MyListFilter.NEW_EPISODES) {
        return MyListUiState(
            loading = false,
            filter = filter,
            newEpisodesCount = news.size,
            favorites =
                news.map {
                    it.toItem()
                },
        )
    }
    val wanted = { type: MyListFilter -> filter == MyListFilter.ALL || filter == type }
    val newEpisodes = news.associate { it.series.id to it.newEpisodes.badge }
    return MyListUiState(
        loading = false,
        filter = filter,
        newEpisodesCount = news.size,
        favorites = kept(favorites, wanted, newEpisodes),
        history = played(history, wanted),
    )
}

private fun kept(
    favorites: Favorites,
    wanted: (MyListFilter) -> Boolean,
    newEpisodes: Map<Long, NewEpisodesBadge>,
): List<FavoriteItem> =
    buildList {
        if (wanted(MyListFilter.SERIES)) {
            favorites.series.forEach {
                val target = MyListTarget.Series(it.id)
                add(FavoriteItem(target, ProviderTitle.card(it.name), it.posterUrl, it.rating, newEpisodes[it.id]))
            }
        }
        if (wanted(MyListFilter.MOVIES)) {
            favorites.movies.forEach {
                add(FavoriteItem(MyListTarget.Movie(it.id), ProviderTitle.card(it.name), it.posterUrl, it.rating))
            }
        }
        if (wanted(MyListFilter.CHANNELS)) {
            favorites.channels.forEach { add(FavoriteItem(MyListTarget.Channel(it.id), it.name, it.logoUrl, null)) }
        }
    }

private fun played(
    history: List<HistoryEntry>,
    wanted: (MyListFilter) -> Boolean,
): List<HistoryItem> =
    MyListHistory
        .of(history, HISTORY_SIZE)
        .filter { entry ->
            when (entry) {
                is HistoryEntry.MovieEntry -> wanted(MyListFilter.MOVIES)
                is HistoryEntry.EpisodeEntry -> wanted(MyListFilter.SERIES)
            }
        }.map { it.toItem() }

private fun SeriesNews.toItem(): FavoriteItem {
    val first = newEpisodes.episodes.min()
    return FavoriteItem(
        MyListTarget.Series(series.id),
        ProviderTitle.card(series.name),
        series.posterUrl,
        series.rating,
        newEpisodes.badge,
        first.season to first.number,
    )
}

private fun HistoryEntry.toItem(): HistoryItem {
    val progress = ResumeRules.progress(position)
    val resumeAt = ResumeRules.resumeAt(position)
    val watched = ResumeRules.isWatched(position)
    val remaining = resumeAt?.takeIf { position.durationMs > it }?.let { position.durationMs - it }
    return when (this) {
        is HistoryEntry.MovieEntry ->
            HistoryItem(
                MyListTarget.Movie(movie.id),
                ProviderTitle.card(movie.name),
                null,
                movie.posterUrl,
                progress,
                resumeAt,
                remaining,
                watched,
            )
        is HistoryEntry.EpisodeEntry ->
            HistoryItem(
                MyListTarget.Series(series.id),
                ProviderTitle.card(series.name),
                episode.season to episode.number,
                series.posterUrl,
                progress,
                resumeAt,
                remaining,
                watched,
            )
    }
}
