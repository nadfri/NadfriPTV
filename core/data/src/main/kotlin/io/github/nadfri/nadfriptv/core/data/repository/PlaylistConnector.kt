package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.data.sync.PlaylistFileOpener
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.UnreadableFileException
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.network.m3u.M3uClient
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import kotlinx.coroutines.flow.firstOrNull
import java.io.IOException
import javax.inject.Inject

sealed interface ConnectResult {
    data class Connected(val playlistId: Long) : ConnectResult

    data class Failed(val error: SyncError) : ConnectResult
}

/** Adds a playlist from the Connexion screen. */
interface PlaylistConnector {
    suspend fun connect(name: String, connection: PlaylistConnection): ConnectResult
}

/**
 * Checks the source first (Xtream login, or the first entries of the M3U), so wrong details are
 * reported on the Connexion screen and nothing is saved. Then saves the playlist as the active one
 * and starts its first sync in the background.
 */
internal class CheckedPlaylistConnector
    @Inject
    constructor(
        private val xtream: XtreamClient,
        private val m3u: M3uClient,
        private val fileOpener: PlaylistFileOpener,
        private val playlists: PlaylistRepository,
        private val preferences: UserPreferencesDataSource,
        private val sync: CatalogSyncController,
    ) : PlaylistConnector {
        override suspend fun connect(name: String, connection: PlaylistConnection): ConnectResult =
            try {
                check(connection)
                val id = playlists.add(name, connection)
                preferences.update { it.copy(activePlaylistId = id) }
                playlists.get(id)?.let(sync::syncNow)
                ConnectResult.Connected(id)
            } catch (e: IOException) {
                ConnectResult.Failed(SyncError.of(e))
            }

        private suspend fun check(connection: PlaylistConnection) {
            when (connection) {
                is PlaylistConnection.Xtream -> xtream.authenticate(connection)
                is PlaylistConnection.M3uUrl -> m3u.download(connection.url).firstOrNull()
                is PlaylistConnection.M3uFile -> checkFile(connection)
            }
        }

        private suspend fun checkFile(connection: PlaylistConnection.M3uFile) {
            try {
                m3u.read { fileOpener.open(connection.uri) }.firstOrNull()
            } catch (e: CatalogException.ServerUnreachable) {
                throw UnreadableFileException(e)
            }
        }
    }
