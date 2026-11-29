package io.github.nadfri.nadfriptv.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException
import kotlin.io.encoding.Base64

/**
 * Connection details of each playlist, encrypted with a Keystore key before they touch the disk.
 * Kept apart from the catalogue database, out of backups, and never logged.
 */
class CredentialStore(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
    private val dispatchers: AppDispatchers,
) {
    suspend fun save(playlistId: Long, connection: PlaylistConnection) {
        val encrypted =
            withContext(dispatchers.default) {
                val plain = Json.encodeToString(StoredConnection.serializer(), connection.toStored())
                Base64.encode(cipher.encrypt(plain.encodeToByteArray()))
            }
        dataStore.edit { it[key(playlistId)] = encrypted }
    }

    /** The connection, or null when none is stored or it can no longer be decrypted (key reset). */
    suspend fun get(playlistId: Long): PlaylistConnection? {
        val encrypted = dataStore.data.first()[key(playlistId)] ?: return null
        return withContext(dispatchers.default) {
            try {
                val plain = cipher.decrypt(Base64.decode(encrypted)).decodeToString()
                Json.decodeFromString(StoredConnection.serializer(), plain).toConnection()
            } catch (_: GeneralSecurityException) {
                null
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }

    suspend fun delete(playlistId: Long) {
        dataStore.edit { it.remove(key(playlistId)) }
    }

    private fun key(playlistId: Long) = stringPreferencesKey("playlist_$playlistId")
}

@Serializable
private sealed interface StoredConnection {
    @Serializable
    @SerialName("xtream")
    data class Xtream(val server: String, val user: String, val password: String) : StoredConnection

    @Serializable
    @SerialName("m3u_url")
    data class M3uUrl(val url: String) : StoredConnection

    @Serializable
    @SerialName("m3u_file")
    data class M3uFile(val uri: String) : StoredConnection
}

private fun PlaylistConnection.toStored(): StoredConnection =
    when (this) {
        is PlaylistConnection.Xtream -> StoredConnection.Xtream(serverUrl, username, password)
        is PlaylistConnection.M3uUrl -> StoredConnection.M3uUrl(url)
        is PlaylistConnection.M3uFile -> StoredConnection.M3uFile(uri)
    }

private fun StoredConnection.toConnection(): PlaylistConnection =
    when (this) {
        is StoredConnection.Xtream -> PlaylistConnection.Xtream(server, user, password)
        is StoredConnection.M3uUrl -> PlaylistConnection.M3uUrl(url)
        is StoredConnection.M3uFile -> PlaylistConnection.M3uFile(uri)
    }
