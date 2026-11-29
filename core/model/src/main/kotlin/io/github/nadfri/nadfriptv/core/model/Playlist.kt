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
)

enum class PlaylistKind { XTREAM, M3U_URL, M3U_FILE }
