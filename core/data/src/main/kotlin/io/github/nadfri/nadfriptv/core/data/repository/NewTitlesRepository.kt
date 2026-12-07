package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.NewTitleDao
import io.github.nadfri.nadfriptv.core.domain.title.NewTitle
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The films and series of one playlist that wear « Nouveau », by id. */
data class NewTitleIds(val movies: Set<Long> = emptySet(), val series: Set<Long> = emptySet())

/**
 * « Nouveau » (SPEC-UX § 9): what an update of the playlist brought, compared with the load before it, for a
 * week. Never the first load of a playlist, nor a date the provider gives: some move every title at once.
 */
interface NewTitlesRepository {
    fun ids(playlistId: Long, type: ContentType): Flow<Set<Long>>

    fun all(playlistId: Long): Flow<NewTitleIds> =
        combine(ids(playlistId, ContentType.MOVIE), ids(playlistId, ContentType.SERIES), ::NewTitleIds)
}

internal class RoomNewTitlesRepository
    @Inject
    constructor(
        private val dao: NewTitleDao,
        private val clock: Clock,
    ) : NewTitlesRepository {
        override fun ids(playlistId: Long, type: ContentType): Flow<Set<Long>> =
            dao
                .observeIds(playlistId, type, since = clock.now() - NewTitle.WINDOW_MS)
                .map { it.toSet() }
                .distinctUntilChanged()
    }
