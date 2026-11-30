package io.github.nadfri.nadfriptv.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistRepository
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncScheduler
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Picks the first screen: Connexion without a playlist, Synchronisation when the first sync never
 * finished, otherwise the app. Also applies the automatic update frequency once per launch.
 */
@HiltViewModel
class StartViewModel
    @Inject
    constructor(
        private val preferences: UserPreferencesDataSource,
        private val playlists: PlaylistRepository,
        private val scheduler: CatalogSyncScheduler,
        private val clock: Clock,
    ) : ViewModel() {
        private val start = MutableStateFlow<NavKey?>(null)

        /** Null while reading the settings (a few milliseconds): show the background only. */
        val startRoute: StateFlow<NavKey?> = start.asStateFlow()

        init {
            viewModelScope.launch {
                val prefs = preferences.preferences.first()
                val playlist = prefs.activePlaylistId?.let { playlists.get(it) }
                start.value =
                    when {
                        playlist == null -> ConnectionRoute
                        playlist.lastSyncAt == null -> SyncRoute(playlist.id)
                        else -> HomeRoute
                    }
                if (playlist?.lastSyncAt != null) {
                    scheduler.onAppStart(playlist, prefs.catalogUpdate, clock.now())
                    scheduler.onAppStartGuide(playlist, prefs.guideUpdate)
                }
            }
        }
    }
