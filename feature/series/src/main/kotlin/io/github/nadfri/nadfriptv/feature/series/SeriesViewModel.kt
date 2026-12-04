package io.github.nadfri.nadfriptv.feature.series

import androidx.paging.PagingData
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.ui.PosterItem
import io.github.nadfri.nadfriptv.core.ui.VodGridViewModel
import io.github.nadfri.nadfriptv.core.ui.toPoster
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Séries (SPEC-UX screen 06): the shared grid, filled with the playlist's séries. */
@HiltViewModel
class SeriesViewModel
    @Inject
    constructor(
        browse: BrowseRepository,
        private val vod: VodRepository,
        favorites: FavoritesRepository,
        dispatchers: AppDispatchers,
        private val clock: Clock,
        newEpisodes: NewEpisodesRepository,
    ) : VodGridViewModel(ContentType.SERIES, browse, vod, favorites, dispatchers, clock, newEpisodes) {
        override fun pages(query: Query): Flow<PagingData<PosterItem>> =
            vod.series(query.playlistId, query.categoryRemoteIds, query.sort).map { page ->
                val now = clock.now()
                page.map { it.toPoster(now) }
            }
    }
