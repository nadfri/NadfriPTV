package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** New episodes in memory, by series id; [launches] records what was played. */
class FakeNewEpisodesRepository : NewEpisodesRepository {
    val bySeries = MutableStateFlow<Map<Long, NewEpisodes>>(emptyMap())
    val launches = mutableListOf<Pair<Long, EpisodeKey>>()

    override fun newEpisodes(playlistId: Long): Flow<Map<Long, NewEpisodes>> = bySeries

    override suspend fun launched(seriesId: Long, episode: EpisodeKey) {
        launches += seriesId to episode
        val left = bySeries.value[seriesId]?.afterLaunching(episode)
        bySeries.value = if (left == null) bySeries.value - seriesId else bySeries.value + (seriesId to left)
    }
}
