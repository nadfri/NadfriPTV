package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.data.repository.NewTitlesRepository
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** « Nouveau » set by the test, the same for every playlist. */
class FakeNewTitlesRepository : NewTitlesRepository {
    val movies = MutableStateFlow(emptySet<Long>())
    val series = MutableStateFlow(emptySet<Long>())

    override fun ids(playlistId: Long, type: ContentType): Flow<Set<Long>> =
        (if (type == ContentType.SERIES) series else movies).map { it }
}
