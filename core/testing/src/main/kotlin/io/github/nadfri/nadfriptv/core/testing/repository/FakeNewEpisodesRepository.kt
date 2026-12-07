package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.SeriesNews
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import io.github.nadfri.nadfriptv.core.model.Series
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/**
 * New episodes in memory, by series id; [series] gives the series they belong to, [launches] records
 * what was played.
 */
class FakeNewEpisodesRepository : NewEpisodesRepository {
    val bySeries = MutableStateFlow<Map<Long, NewEpisodes>>(emptyMap())
    val followed = MutableStateFlow<Set<Long>>(emptySet())
    val series = MutableStateFlow<List<Series>>(emptyList())
    val launches = mutableListOf<Pair<Long, EpisodeKey>>()

    override fun followedSeriesIds(playlistId: Long): Flow<Set<Long>> = followed

    override fun newEpisodes(playlistId: Long): Flow<Map<Long, NewEpisodes>> = bySeries

    override fun seriesWithNewEpisodes(playlistId: Long): Flow<List<SeriesNews>> =
        combine(bySeries, series) { news, known ->
            known
                .mapNotNull { one -> news[one.id]?.let { SeriesNews(one, it) } }
                .sortedByDescending { it.newEpisodes.detectedAt }
        }

    override suspend fun launched(seriesId: Long, episode: EpisodeKey) {
        launches += seriesId to episode
        val left = bySeries.value[seriesId]?.afterLaunching(episode)
        bySeries.value = if (left == null) bySeries.value - seriesId else bySeries.value + (seriesId to left)
    }
}
