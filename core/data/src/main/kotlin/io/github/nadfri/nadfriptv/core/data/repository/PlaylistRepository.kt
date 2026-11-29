package io.github.nadfri.nadfriptv.core.data.repository

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.dao.PlaylistDao
import io.github.nadfri.nadfriptv.core.database.entity.PlaylistEntity
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

/** The user's playlists: names in the database, connection details encrypted apart. */
interface PlaylistRepository {
    val all: Flow<List<Playlist>>

    suspend fun get(id: Long): Playlist?

    suspend fun add(name: String, connection: PlaylistConnection): Long

    suspend fun delete(id: Long)
}

internal class RoomPlaylistRepository
    @Inject
    constructor(
        private val playlists: PlaylistDao,
        private val credentials: CredentialStore,
        private val clock: Clock,
    ) : PlaylistRepository {
        override val all: Flow<List<Playlist>> = playlists.observeAll().map { list -> list.map { it.toModel() } }

        override suspend fun get(id: Long): Playlist? = playlists.get(id)?.toModel()

        override suspend fun add(name: String, connection: PlaylistConnection): Long {
            val id = playlists.insert(PlaylistEntity(name = name, kind = connection.kind, createdAt = clock.now()))
            try {
                credentials.save(id, connection)
            } catch (e: IOException) {
                playlists.delete(id)
                throw e
            }
            return id
        }

        override suspend fun delete(id: Long) {
            playlists.delete(id)
            credentials.delete(id)
        }
    }
