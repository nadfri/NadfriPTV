package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.data.repository.SeriesNews
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.domain.history.MyListHistory
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.HistoryEntry
import io.github.nadfri.nadfriptv.core.ui.NameMarks

/** The filter tabs of Favoris, in their order on screen: always the same, by kind of title. */
enum class MyListFilter { ALL, CHANNELS, MOVIES, SERIES }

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
    /** The first new episode (season, number) of a kept series, shown under its title. */
    val next: Pair<Int, Int>? = null,
    /** Quality and language the provider's name announces, as on the Films and Séries grids. */
    val marks: NameMarks = NameMarks(),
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
    val rating: Float? = null,
    val marks: NameMarks = NameMarks(),
)

/**
 * Favoris (SPEC-UX screen 14): favourites, the series with something new first, then the history,
 * filtered by type.
 */
@Immutable
data class MyListUiState(
    val loading: Boolean = true,
    val filter: MyListFilter = MyListFilter.ALL,
    val favorites: List<FavoriteItem> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
)

internal const val HISTORY_SIZE = 30

internal fun myListOf(
    favorites: Favorites,
    history: List<HistoryEntry>,
    filter: MyListFilter,
    news: List<SeriesNews> = emptyList(),
): MyListUiState {
    val wanted = { type: MyListFilter -> filter == MyListFilter.ALL || filter == type }
    return MyListUiState(
        loading = false,
        filter = filter,
        favorites = kept(favorites, wanted, news.associateBy { it.series.id }),
        history = played(history, wanted),
    )
}

private fun kept(
    favorites: Favorites,
    wanted: (MyListFilter) -> Boolean,
    news: Map<Long, SeriesNews>,
): List<FavoriteItem> =
    buildList {
        if (wanted(MyListFilter.SERIES)) {
            // The series with something new first, in the order they are listed: what to watch next.
            val (fresh, others) = favorites.series.partition { it.id in news }
            fresh.sortedBy { series -> news.keys.indexOf(series.id) }.forEach { add(news.getValue(it.id).toItem()) }
            others.forEach {
                add(
                    FavoriteItem(
                        MyListTarget.Series(it.id),
                        ProviderTitle.card(it.name),
                        it.posterUrl,
                        it.rating,
                        marks = NameMarks.of(it.name),
                    ),
                )
            }
        }
        if (wanted(MyListFilter.MOVIES)) {
            favorites.movies.forEach {
                add(
                    FavoriteItem(
                        MyListTarget.Movie(it.id),
                        ProviderTitle.card(it.name),
                        it.posterUrl,
                        it.rating,
                        marks = NameMarks.of(it.name),
                    ),
                )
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
        NameMarks.of(series.name),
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
                movie.rating,
                NameMarks.of(movie.name),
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
                series.rating,
                NameMarks.of(series.name),
            )
    }
}
