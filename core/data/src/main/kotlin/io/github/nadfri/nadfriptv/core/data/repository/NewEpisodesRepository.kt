package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.NewEpisodesDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.database.entity.NewEpisodesEntity
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.model.Series
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** A followed series and what came out in it. */
data class SeriesNews(val series: Series, val newEpisodes: NewEpisodes)

/** The new episodes of the followed series (SPEC-UX § 4), for their badges. */
interface NewEpisodesRepository {
    /** Kept or started series, independent of the episode notification setting. */
    fun followedSeriesIds(playlistId: Long): Flow<Set<Long>>

    /** By series id; nothing once expired, and nothing at all when the user turned the badges off. */
    fun newEpisodes(playlistId: Long): Flow<Map<Long, NewEpisodes>>

    /** The followed series that have new episodes, the latest found first; same rules as [newEpisodes]. */
    fun seriesWithNewEpisodes(playlistId: Long): Flow<List<SeriesNews>>

    /** [episode] of [seriesId] was launched: it is no longer new. */
    suspend fun launched(
        seriesId: Long,
        episode: EpisodeKey,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomNewEpisodesRepository
    @Inject
    constructor(
        private val store: NewEpisodesDao,
        private val series: SeriesDao,
        private val preferences: UserPreferencesDataSource,
        private val clock: Clock,
    ) : NewEpisodesRepository {
        override fun followedSeriesIds(playlistId: Long): Flow<Set<Long>> =
            series.observeFollowedIds(playlistId).map { it.toSet() }.distinctUntilChanged()

        override fun newEpisodes(playlistId: Long): Flow<Map<Long, NewEpisodes>> =
            whenOn(emptyMap()) {
                store.observeForPlaylist(playlistId).map { list ->
                    val now = clock.now()
                    list.associate { it.seriesId to it.toModel() }.filterValues { !it.isExpired(now) }
                }
            }

        override fun seriesWithNewEpisodes(playlistId: Long): Flow<List<SeriesNews>> =
            whenOn(emptyList()) {
                store.observeSeriesForPlaylist(playlistId).map { list ->
                    val now = clock.now()
                    list
                        .map { SeriesNews(it.series.toModel(), it.newEpisodes.toModel()) }
                        .filterNot { it.newEpisodes.isExpired(now) }
                }
            }

        /** [read] while the user wants the badges, [off] otherwise. */
        private fun <T> whenOn(
            off: T,
            read: () -> Flow<T>,
        ): Flow<T> =
            preferences.preferences
                .map { it.notifyNewEpisodes }
                .distinctUntilChanged()
                .flatMapLatest { on -> if (on) read() else flowOf(off) }

        override suspend fun launched(
            seriesId: Long,
            episode: EpisodeKey,
        ) {
            val current = store.get(seriesId)?.toModel() ?: return
            val left = current.afterLaunching(episode)
            if (left == null) store.delete(seriesId) else store.save(left.toEntity(seriesId))
        }
    }

internal fun NewEpisodesEntity.toModel() =
    NewEpisodes(
        episodes =
            episodes.split(',').filter { it.isNotBlank() }.mapTo(mutableSetOf()) { key ->
                val (season, number) = key.split(':').map(String::toInt)
                EpisodeKey(season, number)
            },
        seasonsKnownBefore =
            seasonsKnownBefore.split(',').filter { it.isNotBlank() }.mapTo(mutableSetOf(), String::toInt),
        detectedAt = detectedAt,
    )

internal fun NewEpisodes.toEntity(seriesId: Long) =
    NewEpisodesEntity(
        seriesId = seriesId,
        episodes = episodes.sorted().joinToString(",") { "${it.season}:${it.number}" },
        seasonsKnownBefore = seasonsKnownBefore.sorted().joinToString(","),
        detectedAt = detectedAt,
    )
