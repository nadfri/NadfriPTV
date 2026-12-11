package io.github.nadfri.nadfriptv.feature.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.common.ticks
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.domain.browse.LiveSelection
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.ui.PageUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * TV en direct (SPEC-UX screen 04): provider categories on the left, the channels of the selected one
 * as the provider lists them, and what the focused channel shows now and next.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LiveViewModel
    @Inject
    constructor(
        private val browse: BrowseRepository,
        private val favorites: FavoritesRepository,
        dispatchers: AppDispatchers,
        clock: Clock,
        sync: CatalogSyncController,
    ) : ViewModel() {
        private val updater = PageUpdater(browse, sync, clock)
        private val selectedKey = MutableStateFlow<String?>(null)
        private val focusedKey = MutableStateFlow<String?>(null)
        private val minutes = clock.ticks(MINUTE_MS).shareIn(viewModelScope, SharingStarted.WhileSubscribed(), 1)

        private val catalog: Flow<LiveSelection> =
            browse.session
                .flatMapLatest { session ->
                    if (session == null) return@flatMapLatest flowOf(LiveSelection.Empty)
                    val id = session.playlist.id
                    LiveSelection.of(
                        browse.liveCategories(id),
                        browse.liveCategorySettings(id),
                        selectedKey,
                        favorites.favoriteChannels(id),
                        browse.recentChannels(id, RECENT_LIMIT),
                    ) { remoteIds -> browse.channels(id, remoteIds) }
                }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(), 1)

        /** Programmes of the listed channels over the next hours; read again when the hour changes. */
        private val programs: Flow<List<EpgProgram>> =
            combine(
                browse.session,
                catalog,
                minutes.map { it - it % HOUR_MS }.distinctUntilChanged(),
            ) { session, catalog, hour ->
                Triple(session?.playlist?.id, catalog.channels.mapNotNull { it.channel.epgChannelId }, hour)
            }.distinctUntilChanged()
                .flatMapLatest { (playlistId, ids, hour) ->
                    if (playlistId == null ||
                        ids.isEmpty()
                    ) {
                        flowOf(emptyList())
                    } else {
                        browse.guide(playlistId, ids, hour, hour + GUIDE_SPAN_MS)
                    }
                }

        private val favoriteIds: Flow<Set<Long>> =
            browse.session.flatMapLatest { session ->
                val id = session?.playlist?.id
                if (id == null) flowOf(emptySet()) else favorites.favoriteIds(id, ContentType.LIVE)
            }

        /**
         * The channels with what each shows now, built off the main thread: hundreds of channels and
         * their programmes, rebuilt when the list, the guide or the minute changes, never on a focus move.
         */
        private val listing: Flow<LiveUiState> =
            combine(catalog, programs, minutes, favoriteIds, ::liveUiStateOf).flowOn(dispatchers.default)

        val uiState: StateFlow<LiveUiState> =
            combine(listing, focusedKey, updater.state(ContentType.LIVE)) { listing, focused, update ->
                listing.previewing(focused).copy(update = update)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LiveUiState())

        fun onSelectCategory(key: String) {
            selectedKey.value = key
            focusedKey.value = null
        }

        /** « Mettre à jour »: the channels alone. */
        fun onUpdate() {
            viewModelScope.launch { updater.start(ContentType.LIVE) }
        }

        fun onFocusChannel(key: String) {
            focusedKey.value = key
        }

        /** Holding OK on a channel adds it to Favoris, or takes it out. */
        fun onToggleFavorite(channelId: Long) {
            val kept = uiState.value.channels.any { it.channelId == channelId && it.favorite }
            viewModelScope.launch {
                val playlistId =
                    browse.session
                        .first()
                        ?.playlist
                        ?.id ?: return@launch
                favorites.setFavorite(playlistId, ContentType.LIVE, channelId, !kept)
            }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val MINUTE_MS = 60_000L
            const val HOUR_MS = 3_600_000L
            const val RECENT_LIMIT = 30

            /** Enough for « now » and « next » even for long programmes. */
            const val GUIDE_SPAN_MS = 12 * HOUR_MS
        }
    }
