package io.github.nadfri.nadfriptv.core.ui

import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.domain.playback.ResumeRules
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * What a grid of films or series adds to its posters, for the active playlist: a heart on the kept
 * ones, the seasons of the opened series, « Nouveau » or episode news, and the bar of the started films.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun posterMarks(
    type: ContentType,
    browse: BrowseRepository,
    vod: VodRepository,
    favorites: FavoritesRepository,
    newTitles: NewTitlesRepository,
    newEpisodes: NewEpisodesRepository? = null,
): Flow<GridMarks> {
    val favoriteIds =
        browse.session.flatMapLatest { session ->
            if (session == null) flowOf(emptySet()) else favorites.favoriteIds(session.playlist.id, type)
        }
    val seasonCounts =
        browse.session.flatMapLatest { session ->
            if (session == null ||
                type != ContentType.SERIES
            ) {
                flowOf(emptyMap())
            } else {
                vod.seasonCounts(session.playlist.id)
            }
        }
    val progress =
        if (type != ContentType.MOVIE) {
            flowOf(emptyMap())
        } else {
            vod.positions(type).map { positions ->
                positions
                    .mapNotNull { position ->
                        ResumeRules.progress(position)?.let { position.contentId to it }
                    }.toMap()
            }
        }
    val badges =
        browse.session
            .map { it?.playlist?.id }
            .distinctUntilChanged()
            .flatMapLatest { id -> if (id == null) flowOf(TitleBadges()) else badges(id, type, newTitles, newEpisodes) }
    return combine(favoriteIds, seasonCounts, progress, badges, ::GridMarks)
}

/** « Nouveau » on what the last updates brought; on followed series, their new episodes instead. */
private fun badges(
    playlistId: Long,
    type: ContentType,
    newTitles: NewTitlesRepository,
    newEpisodes: NewEpisodesRepository?,
): Flow<TitleBadges> {
    val fresh = newTitles.ids(playlistId, type)
    if (newEpisodes == null || type != ContentType.SERIES) return fresh.map { TitleBadges(newIds = it) }
    return combine(fresh, newEpisodes.followedSeriesIds(playlistId), newEpisodes.newEpisodes(playlistId)) {
        ids,
        followed,
        news,
        ->
        TitleBadges(ids, followed, news.mapValues { it.value.badge })
    }
}
