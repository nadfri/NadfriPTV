package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.database.dao.PlaybackPositionDao
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamUrls
import javax.inject.Inject

/** What the player needs: the link to play, the detail sheet, and where the user stopped. */
class PlaybackRepository
    @Inject
    internal constructor(
        private val credentials: CredentialStore,
        private val positions: PlaybackPositionDao,
        private val xtream: XtreamClient,
    ) {
        /** The link to give the player, or null when the playlist has no usable connection any more. */
        suspend fun streamUrl(playlistId: Long, type: ContentType, stream: StreamLocator): String? =
            when (stream) {
                is StreamLocator.Direct -> stream.url
                is StreamLocator.Xtream ->
                    (credentials.get(playlistId) as? PlaylistConnection.Xtream)
                        ?.let { XtreamUrls.stream(it, type, stream.streamId, stream.containerExtension) }
            }

        /** Loaded from the server when the sheet is opened; null for M3U playlists, which have none. */
        suspend fun movieDetails(playlistId: Long, stream: StreamLocator): MovieDetails? {
            if (stream !is StreamLocator.Xtream) return null
            val connection = credentials.get(playlistId) as? PlaylistConnection.Xtream
            return connection?.let { xtream.movieDetails(it, stream.streamId) }
        }

        suspend fun savePosition(position: PlaybackPosition) = positions.save(position.toEntity())

        suspend fun position(type: ContentType, contentId: Long): PlaybackPosition? =
            positions
                .get(
                    type,
                    contentId,
                )?.toModel()
    }
