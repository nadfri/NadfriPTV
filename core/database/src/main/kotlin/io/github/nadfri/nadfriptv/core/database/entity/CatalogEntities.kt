package io.github.nadfri.nadfriptv.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.nadfri.nadfriptv.core.model.ContentType

/*
 * Catalogue tables. Each row keeps the provider's id (`remoteId`) and a hash of its content
 * (`contentHash`): a sync compares them and only writes what was added, changed or removed, so row
 * ids stay stable (favourites and resume positions survive an update).
 */

@Entity(
    tableName = "categories",
    foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["playlistId", "type", "remoteId"], unique = true)],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val type: ContentType,
    val remoteId: String,
    val name: String,
    val position: Int,
    val contentHash: Int,
)

@Entity(
    tableName = "channels",
    foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["playlistId", "remoteId"], unique = true),
        Index(value = ["playlistId", "categoryRemoteId"]),
    ],
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val remoteId: String,
    val name: String,
    val number: Int?,
    val logoUrl: String?,
    val categoryRemoteId: String?,
    val epgChannelId: String?,
    val streamUrl: String?,
    val containerExtension: String?,
    val contentHash: Int,
)

@Entity(
    tableName = "movies",
    foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["playlistId", "remoteId"], unique = true),
        Index(value = ["playlistId", "addedAt"]),
        Index(value = ["playlistId", "rating"]),
        // One per sort of the category grids (SPEC-UX § 9), so each page is read in index order.
        Index(value = ["playlistId", "categoryRemoteId", "addedAt"]),
        Index(value = ["playlistId", "categoryRemoteId", "rating"]),
        Index(value = ["playlistId", "categoryRemoteId", "sortName"]),
    ],
)
data class MovieEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val remoteId: String,
    val name: String,
    val categoryRemoteId: String?,
    val posterUrl: String?,
    val rating: Float?,
    val year: Int?,
    val addedAt: Long?,
    val streamUrl: String?,
    val containerExtension: String?,
    val contentHash: Int,
    /** [name] without accents or case, for the A → Z sort: « Étoile » sits with the E. */
    @ColumnInfo(defaultValue = "") val sortName: String = "",
)

@Entity(
    tableName = "series",
    foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["playlistId", "remoteId"], unique = true),
        Index(value = ["playlistId", "lastModifiedAt"]),
        Index(value = ["playlistId", "rating"]),
        // One per sort of the category grids (SPEC-UX § 9), so each page is read in index order.
        Index(value = ["playlistId", "categoryRemoteId", "lastModifiedAt"]),
        Index(value = ["playlistId", "categoryRemoteId", "rating"]),
        Index(value = ["playlistId", "categoryRemoteId", "sortName"]),
    ],
)
data class SeriesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val remoteId: String,
    val name: String,
    val categoryRemoteId: String?,
    val posterUrl: String?,
    val rating: Float?,
    val year: Int?,
    val lastModifiedAt: Long?,
    val contentHash: Int,
    /** [name] without accents or case, for the A → Z sort. */
    @ColumnInfo(defaultValue = "") val sortName: String = "",
)

@Entity(
    tableName = "episodes",
    foreignKeys = [ForeignKey(SeriesEntity::class, ["id"], ["seriesId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["seriesId", "remoteId"], unique = true)],
)
data class EpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seriesId: Long,
    val remoteId: String,
    val season: Int,
    val number: Int,
    val title: String,
    val durationSeconds: Int?,
    val plot: String?,
    val streamUrl: String?,
    val containerExtension: String?,
    val contentHash: Int,
    /** A still of the episode, from the provider (added in version 4). */
    val imageUrl: String? = null,
)

@Entity(tableName = "playback_positions", primaryKeys = ["contentType", "contentId"])
data class PlaybackPositionEntity(
    val contentType: ContentType,
    val contentId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)

/** What a sync needs to know about an existing row. */
data class SyncKey(val id: Long, val remoteId: String, val contentHash: Int)
