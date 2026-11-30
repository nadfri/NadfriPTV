package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.dao.EpgDao
import io.github.nadfri.nadfriptv.core.database.dao.MAX_SQL_VARIABLES
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Read side of the TV guide, filled by the guide sync. */
internal class GuideRepository
    @Inject
    constructor(
        private val epg: EpgDao,
    ) {
        /**
         * Programmes of [epgChannelIds] overlapping [from, to), sorted by start. Queried in chunks:
         * old Android versions limit the number of values in one statement.
         */
        fun programs(playlistId: Long, epgChannelIds: List<String>, from: Long, to: Long): Flow<List<EpgProgram>> {
            val chunks = epgChannelIds.distinct().chunked(IDS_PER_QUERY)
            if (chunks.isEmpty()) return flowOf(emptyList())
            return combine(chunks.map { epg.observeBetween(playlistId, it, from, to) }) { parts ->
                parts.flatMap { part -> part.map { it.toModel() } }
            }
        }

        private companion object {
            /** Room adds the playlist id and the two bounds to the statement. */
            const val IDS_PER_QUERY = MAX_SQL_VARIABLES - 3
        }
    }
