package io.github.nadfri.nadfriptv.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One programme of the TV guide, keyed by the channel's guide id (`epgChannelId`). The guide is
 * replaced as a whole at each guide update; only the window the screens show is kept.
 */
@Entity(
    tableName = "epg_programs",
    foreignKeys = [ForeignKey(PlaylistEntity::class, ["id"], ["playlistId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["playlistId", "epgChannelId", "startAt"])],
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val epgChannelId: String,
    val startAt: Long,
    val endAt: Long,
    val title: String,
    val description: String?,
)
