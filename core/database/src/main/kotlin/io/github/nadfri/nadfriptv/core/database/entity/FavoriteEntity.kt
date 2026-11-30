package io.github.nadfri.nadfriptv.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import io.github.nadfri.nadfriptv.core.model.ContentType

/**
 * A movie, series or channel in « Ma liste ». It points at the catalogue row id, which a sync keeps
 * stable; a row the provider removed simply drops out of the joins that read the list.
 */
@Entity(
    tableName = "favorites",
    primaryKeys = ["contentType", "contentId"],
    foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["playlistId", "contentType", "addedAt"])],
)
data class FavoriteEntity(
    val contentType: ContentType,
    val contentId: Long,
    val playlistId: Long,
    val addedAt: Long,
)
