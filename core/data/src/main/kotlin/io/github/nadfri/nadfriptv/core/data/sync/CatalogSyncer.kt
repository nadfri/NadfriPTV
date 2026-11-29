package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.PlaylistDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.m3u.M3uClient
import java.io.InputStream
import javax.inject.Inject

/** Opens a local playlist file picked by the user (a content URI on Android). */
fun interface PlaylistFileOpener {
    fun open(uri: String): InputStream
}

/** Thrown when a playlist has no usable connection details (never saved, or the key was reset). */
class MissingConnectionException : IllegalStateException("The playlist connection details are missing")

/** Entry point of every catalogue update, whatever the kind of playlist. */
class CatalogSyncer
    @Inject
    internal constructor(
        private val credentials: CredentialStore,
        private val playlists: PlaylistDao,
        private val seriesDao: SeriesDao,
        private val xtream: XtreamCatalogSync,
        private val m3u: M3uCatalogSync,
        private val m3uClient: M3uClient,
        private val fileOpener: PlaylistFileOpener,
        private val clock: Clock,
    ) {
        suspend fun sync(playlistId: Long): SyncReport {
            val report =
                when (val connection = credentials.get(playlistId) ?: throw MissingConnectionException()) {
                    is PlaylistConnection.Xtream -> xtream.sync(playlistId, connection)
                    is PlaylistConnection.M3uUrl -> m3u.sync(playlistId, m3uClient.download(connection.url))
                    is PlaylistConnection.M3uFile ->
                        m3u.sync(
                            playlistId,
                            m3uClient.read { fileOpener.open(connection.uri) },
                        )
                }
            playlists.setLastSync(playlistId, clock.now())
            return report
        }

        /**
         * Loads the episodes of an Xtream series when the user opens it. M3U series need nothing: their
         * episodes come with the playlist.
         */
        suspend fun syncEpisodes(seriesId: Long): SyncCounts {
            val series = seriesDao.get(seriesId) ?: return SyncCounts()
            val connection = credentials.get(series.playlistId) as? PlaylistConnection.Xtream
            return connection?.let { xtream.syncEpisodes(seriesId, series.remoteId, it) } ?: SyncCounts()
        }
    }
