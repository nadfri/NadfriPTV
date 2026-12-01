package io.github.nadfri.nadfriptv.feature.favorites

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.data.repository.Favorites
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import io.github.nadfri.nadfriptv.core.domain.history.MyListHistory
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.domain.title.ProviderTitle
import io.github.nadfri.nadfriptv.core.model.HistoryEntry

/** The filter tabs of Favoris, in their order on screen. */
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
    val watched: Boolean,
)

/** Favoris (SPEC-UX screen 14): favourites, then the history, filtered by type. */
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
    newEpisodes: Map<Long, NewEpisodes> = emptyMap(),
): MyListUiState {
    val wanted = { type: MyListFilter -> filter == MyListFilter.ALL || filter == type }
    val kept =
        buildList {
            if (wanted(MyListFilter.SERIES)) {
                favorites.series.forEach {
                    val badge = newEpisodes[it.id]?.badge
                    add(
                        FavoriteItem(
                            MyListTarget.Series(it.id),
                            ProviderTitle.card(it.name),
                            it.posterUrl,
                            it.rating,
                            badge,
                        ),
                    )
                }
            }
            if (wanted(MyListFilter.MOVIES)) {
                favorites.movies.forEach {
                    add(
                        FavoriteItem(MyListTarget.Movie(it.id), ProviderTitle.card(it.name), it.posterUrl, it.rating),
                    )
                }
            }
            if (wanted(MyListFilter.CHANNELS)) {
                favorites.channels.forEach { add(FavoriteItem(MyListTarget.Channel(it.id), it.name, it.logoUrl, null)) }
            }
        }
    val played =
        MyListHistory
            .of(history, HISTORY_SIZE)
            .filter { entry ->
                when (entry) {
                    is HistoryEntry.MovieEntry -> wanted(MyListFilter.MOVIES)
                    is HistoryEntry.EpisodeEntry -> wanted(MyListFilter.SERIES)
                }
            }.map { it.toItem() }
    return MyListUiState(loading = false, filter = filter, favorites = kept, history = played)
}

private fun HistoryEntry.toItem(): HistoryItem {
    val progress = ResumeRules.progress(position)
    val resumeAt = ResumeRules.resumeAt(position)
    val watched = ResumeRules.isWatched(position)
    return when (this) {
        is HistoryEntry.MovieEntry ->
            HistoryItem(
                MyListTarget.Movie(movie.id),
                ProviderTitle.card(movie.name),
                null,
                movie.posterUrl,
                progress,
                resumeAt,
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
                watched,
            )
    }
}
