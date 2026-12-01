package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.toEntity
import io.github.nadfri.nadfriptv.core.data.repository.toModel
import io.github.nadfri.nadfriptv.core.database.dao.EpisodeDao
import io.github.nadfri.nadfriptv.core.database.dao.NewEpisodesDao
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodes
import javax.inject.Inject

/**
 * Compares the episodes of a series before and after they are loaded again, and keeps what is new
 * for its badge (SPEC-UX § 4).
 */
internal class NewEpisodesTracker
    @Inject
    constructor(
        private val episodes: EpisodeDao,
        private val store: NewEpisodesDao,
        private val clock: Clock,
    ) {
        /** The episodes of [seriesId] known now, to give back to [update] once they are loaded again. */
        suspend fun known(seriesId: Long): Set<EpisodeKey> =
            episodes.numbersOfSeries(seriesId).mapTo(mutableSetOf()) { EpisodeKey(it.season, it.number) }

        suspend fun update(
            seriesId: Long,
            knownBefore: Set<EpisodeKey>,
        ) {
            val previous = store.get(seriesId)?.toModel()
            val next = NewEpisodes.detect(previous, knownBefore, known(seriesId), clock.now())
            if (next == null) store.delete(seriesId) else store.save(next.toEntity(seriesId))
        }
    }
