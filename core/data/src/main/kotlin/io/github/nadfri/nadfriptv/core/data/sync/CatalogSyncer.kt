package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.NewTitleDao
import io.github.nadfri.nadfriptv.core.database.dao.PlaylistDao
import io.github.nadfri.nadfriptv.core.database.dao.SeriesDao
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.domain.title.NewTitle
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.network.m3u.M3uClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

/** Opens a local playlist file picked by the user (a content URI on Android). */
fun interface PlaylistFileOpener {
    fun open(uri: String): InputStream
}

/** Thrown when a playlist has no usable connection details (never saved, or the key was reset). */
class MissingConnectionException : IllegalStateException("The playlist connection details are missing")

/** Entry point of every catalogue update, whatever the kind of playlist. */
@Singleton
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
        private val newEpisodes: NewEpisodesTracker,
        private val preferences: UserPreferencesDataSource,
        private val newTitles: NewTitleDao,
    ) {
        private val lock = Mutex()

        /**
         * Two syncs never run at once (a scheduled one and a manual one): the second waits. [only] updates
         * that type alone, from its own screen; an M3U playlist is one file, so it is read whole all the same.
         */
        suspend fun sync(
            playlistId: Long,
            only: ContentType? = null,
            listener: SyncProgressListener = SyncProgressListener.None,
        ): SyncReport = lock.withLock { syncUnlocked(playlistId, only, listener) }

        private suspend fun syncUnlocked(
            playlistId: Long,
            only: ContentType?,
            listener: SyncProgressListener,
        ): SyncReport {
            val firstLoad = playlists.get(playlistId)?.lastSyncAt == null
            val connection = credentials.get(playlistId) ?: throw MissingConnectionException()
            val report =
                when (connection) {
                    is PlaylistConnection.Xtream -> xtream.sync(playlistId, connection, listener, only)
                    is PlaylistConnection.M3uUrl -> m3u.sync(playlistId, m3uClient.download(connection.url), listener)
                    is PlaylistConnection.M3uFile -> syncFile(playlistId, connection, listener)
                }
            val now = clock.now()
            val alone = only?.takeIf { connection is PlaylistConnection.Xtream && !firstLoad }
            when (alone) {
                null -> playlists.setLastSync(playlistId, now)
                ContentType.LIVE -> playlists.setLiveSync(playlistId, now)
                ContentType.MOVIE -> playlists.setMovieSync(playlistId, now)
                ContentType.SERIES -> playlists.setSeriesSync(playlistId, now)
            }
            // « Nouveau » lasts a week; what is older goes now, not one by one as posters are read.
            newTitles.deleteBefore(now - NewTitle.WINDOW_MS)
            return if (firstLoad) report else report.copy(news = SyncNews(report.movies.added, report.series.added))
        }

        private suspend fun syncFile(
            playlistId: Long,
            connection: PlaylistConnection.M3uFile,
            listener: SyncProgressListener,
        ): SyncReport =
            try {
                m3u.sync(playlistId, m3uClient.read { fileOpener.open(connection.uri) }, listener)
            } catch (e: CatalogException.ServerUnreachable) {
                throw UnreadableFileException(e)
            }

        /**
         * Loads the episodes of an Xtream series when the user opens it, and keeps those that are new for
         * its badge. M3U series need nothing: their episodes come with the playlist.
         */
        suspend fun syncEpisodes(seriesId: Long): EpisodesSync {
            val series = seriesDao.get(seriesId)
            val connection = series?.let { credentials.get(it.playlistId) } as? PlaylistConnection.Xtream
            if (series == null || connection == null) return EpisodesSync()
            val known = newEpisodes.known(seriesId)
            val sync = xtream.syncEpisodes(seriesId, series.remoteId, connection)
            newEpisodes.update(seriesId, known)
            return sync
        }

        /**
         * After an update, loads again the episodes of the series the user follows (Favoris, or an episode
         * started), one after the other, for the « nouveaux épisodes » badges. A series that cannot be
         * read is skipped; nothing is asked when the user turned the badges off.
         */
        suspend fun checkFollowedSeries(playlistId: Long) {
            if (!preferences.preferences.first().notifyNewEpisodes) return
            seriesDao.followedIds(playlistId, MAX_FOLLOWED_SERIES).forEach { seriesId ->
                try {
                    syncEpisodes(seriesId)
                } catch (_: IOException) {
                    // Another series may answer: the badge of this one waits for the next update.
                }
            }
        }

        private companion object {
            /** The provider is asked once per series: a few dozen at most after each update. */
            const val MAX_FOLLOWED_SERIES = 40
        }
    }
