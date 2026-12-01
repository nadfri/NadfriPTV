package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.NewEpisodesDao
import io.github.nadfri.nadfriptv.core.database.entity.NewEpisodesEntity
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The new episodes of the followed series (SPEC-UX § 4), for their badges. */
interface NewEpisodesRepository {
    /** By series id; nothing once expired, and nothing at all when the user turned the badges off. */
    fun newEpisodes(playlistId: Long): Flow<Map<Long, NewEpisodes>>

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
        private val preferences: UserPreferencesDataSource,
        private val clock: Clock,
    ) : NewEpisodesRepository {
        override fun newEpisodes(playlistId: Long): Flow<Map<Long, NewEpisodes>> =
            preferences.preferences
                .map { it.notifyNewEpisodes }
                .distinctUntilChanged()
                .flatMapLatest { on ->
                    if (!on) {
                        flowOf(emptyMap())
                    } else {
                        store.observeForPlaylist(playlistId).map { list ->
                            val now = clock.now()
                            list.associate { it.seriesId to it.toModel() }.filterValues { !it.isExpired(now) }
                        }
                    }
                }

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
