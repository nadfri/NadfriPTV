package io.github.nadfri.nadfriptv.core.model

/**
 * A playlist the user added. It holds no connection detail: server, user name, password or M3U link
 * live encrypted in the credential store ([PlaylistConnection]), never in the database.
 */
data class Playlist(
    val id: Long,
    val name: String,
    val kind: PlaylistKind,
    val lastSyncAt: Long?,
    /** When the channels, films or series alone were last updated, from their own screen. */
    val typeSyncAt: Map<ContentType, Long> = emptyMap(),
) {
    /** Last update that covered [type]: the whole catalogue, or that type alone. */
    fun lastSyncOf(type: ContentType): Long? = listOfNotNull(lastSyncAt, typeSyncAt[type]).maxOrNull()
}

enum class PlaylistKind { XTREAM, M3U_URL, M3U_FILE }
