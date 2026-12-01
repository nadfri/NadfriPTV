package io.github.nadfri.nadfriptv.feature.epg

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.common.ticks
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.domain.browse.LiveSelection
import io.github.nadfri.nadfriptv.core.domain.guide.GuideWindow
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Guide TV (SPEC-UX screen 05): the channels of a category against a time window that moves by
 * half hours (◀ ▶) or by day, and the details of the focused programme.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GuideViewModel
    @Inject
    constructor(
        private val browse: BrowseRepository,
        dispatchers: AppDispatchers,
        clock: Clock,
    ) : ViewModel() {
        private val selectedKey = MutableStateFlow<String?>(null)
        private val focusedKey = MutableStateFlow<String?>(null)

        /** Half hours from the default window, which itself follows the clock. */
        private val offset = MutableStateFlow(0)
        private val minutes = clock.ticks(MINUTE_MS).shareIn(viewModelScope, SharingStarted.WhileSubscribed(), 1)

        private val selection: Flow<LiveSelection> =
            browse.session
                .flatMapLatest { session ->
                    if (session == null) return@flatMapLatest flowOf(LiveSelection.Empty)
                    val id = session.playlist.id
                    LiveSelection.of(
                        browse.liveCategories(id),
                        browse.liveCategorySettings(id),
                        selectedKey,
                        session.preferences.preferredQuality,
                    ) { remoteIds -> browse.channels(id, remoteIds) }
                }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(), 1)

        private val window: Flow<GuideWindow> =
            combine(minutes.map { GuideWindow.around(it) }.distinctUntilChanged(), offset) { base, steps ->
                base.shifted(steps)
            }.distinctUntilChanged().shareIn(viewModelScope, SharingStarted.WhileSubscribed(), 1)

        private val programs: Flow<List<EpgProgram>> =
            combine(browse.session, selection, window) { session, selection, window ->
                Triple(session?.playlist?.id, selection.channels.mapNotNull { it.channel.epgChannelId }, window)
            }.distinctUntilChanged()
                .flatMapLatest { (playlistId, ids, window) ->
                    if (playlistId == null || ids.isEmpty()) {
                        flowOf(emptyList())
                    } else {
                        browse.guide(playlistId, ids, window.start, window.end)
                    }
                }

        /**
         * The rows of programmes placed in the window, built off the main thread: rebuilt when the list,
         * the window or the minute changes, never on a focus move.
         */
        private val grid: Flow<GuideUiState> =
            combine(selection, window, programs, minutes) { selection, window, programs, now ->
                guideUiStateOf(selection, window, offset.value, programs, now)
            }.flowOn(dispatchers.default)

        val uiState: StateFlow<GuideUiState> =
            combine(grid, focusedKey) { grid, focused -> grid.focusing(focused) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GuideUiState())

        fun onSelectCategory(key: String) {
            selectedKey.value = key
            focusedKey.value = null
        }

        fun onFocusProgram(key: String) {
            focusedKey.value = key
        }

        /** ◀ ▶ at the edge of the grid: half an hour earlier or later. */
        fun onShift(steps: Int) {
            offset.update { GuideBounds.clamp(it + steps) }
        }

        /** Day tabs: the same time of day, [day] days later (0 is now). */
        fun onSelectDay(day: Int) {
            offset.value = GuideBounds.clamp(day * GuideBounds.DAY_STEPS)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val MINUTE_MS = 60_000L
        }
    }
