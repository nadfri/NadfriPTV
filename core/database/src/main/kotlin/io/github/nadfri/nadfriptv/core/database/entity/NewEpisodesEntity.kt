package io.github.nadfri.nadfriptv.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Episodes of a followed series that appeared since the user last looked (SPEC-UX § 4), until each is
 * launched or 14 days pass. Episodes are written « season:number » and joined by commas, the seasons the
 * user had before by commas too. Removed with the series.
 */
@Entity(
    tableName = "new_episodes",
    foreignKeys = [ForeignKey(SeriesEntity::class, ["id"], ["seriesId"], onDelete = ForeignKey.CASCADE)],
)
data class NewEpisodesEntity(
    @PrimaryKey val seriesId: Long,
    val episodes: String,
    val seasonsKnownBefore: String,
    val detectedAt: Long,
)
