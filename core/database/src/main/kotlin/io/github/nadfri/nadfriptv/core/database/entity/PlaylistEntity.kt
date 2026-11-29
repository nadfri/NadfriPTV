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
    val lastSyncAt: Long? = null,
)
