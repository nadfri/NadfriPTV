package io.github.nadfri.nadfriptv.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import io.github.nadfri.nadfriptv.core.model.ContentType

/**
 * A film or series that appeared in an update of its playlist, never in its first load (SPEC-UX § 9):
 * its poster wears « Nouveau » for a week. Removed with the playlist, or after the week by the next update.
 */
@Entity(
    tableName = "new_titles",
    primaryKeys = ["contentType", "contentId"],
    foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["playlistId", "contentType", "discoveredAt"])],
)
data class NewTitleEntity(
    val contentType: ContentType,
    val contentId: Long,
    val playlistId: Long,
    val discoveredAt: Long,
)
