package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.dao.MovieDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/** Counts what each « Voir tout » of Home lists, for its card: « 128 films ». */
internal class SeeAllCounter
    @Inject
    constructor(
        private val movies: MovieDao,
        private val series: SeriesDao,
    ) {
        fun counts(playlistId: Long): Flow<SeeAllCounts> =
            combine(
                movies.observeTotal(playlistId),
                movies.observeRatedTotal(playlistId),
                series.observeTotal(playlistId),
                series.observeRatedTotal(playlistId),
                ::SeeAllCounts,
            )
    }
