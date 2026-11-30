package io.github.nadfri.nadfriptv.feature.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.common.ticks
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.domain.browse.LiveBrowsing
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * TV en direct (SPEC-UX screen 04): merged categories on the left, the channels of the selected one
 * in the preferred quality, and what the focused channel shows now and next.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LiveViewModel
    @Inject
    constructor(
        private val browse: BrowseRepository,
        clock: Clock,
    ) : ViewModel() {
        private val selectedKey = MutableStateFlow<String?>(null)
        private val focusedKey = MutableStateFlow<String?>(null)
        private val minutes = clock.ticks(MINUTE_MS).shareIn(viewModelScope, SharingStarted.WhileSubscribed(), 1)

        private val catalog: Flow<LiveCatalog> =
            browse.session
                .flatMapLatest { session ->
                    if (session == null) return@flatMapLatest flowOf(LiveCatalog(loading = false))
                    val id = session.playlist.id
                    val categories =
                        combine(browse.liveCategories(id), browse.liveCategorySettings(id), LiveBrowsing::categories)
                    combine(categories, selectedKey) { all, key ->
                        all to
                            (all.firstOrNull { it.key == key } ?: all.firstOrNull())
                    }.distinctUntilChanged()
                        .flatMapLatest { (all, selected) ->
                            if (selected ==
                                null
                            ) {
                                return@flatMapLatest flowOf(LiveCatalog(all, null, emptyList(), false))
                            }
                            browse.channels(id, selected.remoteIds).map { channels ->
                                LiveCatalog(
                                    all,
                                    selected,
                                    LiveBrowsing.channels(channels, session.preferences.preferredQuality),
                                    false,
                                )
                            }
                        }
                }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(), 1)

        /** Programmes of the listed channels over the next hours; read again when the hour changes. */
        private val programs: Flow<List<EpgProgram>> =
            combine(
                browse.session,
                catalog,
                minutes.map { it - it % HOUR_MS }.distinctUntilChanged(),
            ) { session, catalog, hour ->
                Triple(session?.playlist?.id, catalog.choices.mapNotNull { it.channel.epgChannelId }, hour)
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

        val uiState: StateFlow<LiveUiState> =
            combine(catalog, programs, focusedKey, minutes, ::liveUiStateOf)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LiveUiState())

        fun onSelectCategory(key: String) {
            selectedKey.value = key
            focusedKey.value = null
        }

        fun onFocusChannel(key: String) {
            focusedKey.value = key
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val MINUTE_MS = 60_000L
            const val HOUR_MS = 3_600_000L

            /** Enough for « now » and « next » even for long programmes. */
            const val GUIDE_SPAN_MS = 12 * HOUR_MS
        }
    }
