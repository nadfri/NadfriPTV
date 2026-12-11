package io.github.nadfri.nadfriptv.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.nadfri.nadfriptv.core.model.PlaylistKind

/** No connection detail here: those are encrypted in the credential store. */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: PlaylistKind,
    val createdAt: Long,
    /** Last update of the whole catalogue. */
    val lastSyncAt: Long? = null,
    /** Last update of the channels alone, from TV en direct (added in version 8). */
    val liveSyncAt: Long? = null,
    /** Last update of the films alone, from Films. */
    val movieSyncAt: Long? = null,
    /** Last update of the series alone, from Séries. */
    val seriesSyncAt: Long? = null,
)
