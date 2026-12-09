package io.github.nadfri.nadfriptv.core.database.dao

import androidx.room.Dao
import androidx.room.Query

/** One search result, with only what the result grid and the filters need. */
data class SearchRow(
    val id: Long,
    val name: String,
    val imageUrl: String?,
    val rating: Float?,
    val year: Int?,
    val categoryRemoteId: String?,
)

/**
 * Search in the names of a playlist (FTS4, accents and case ignored). [query] is an FTS expression built
 * by `FtsQuery`; [start] (`avatar%`) and [wordStart] (`% avatar%`) are the text typed, normalised like the
 * sort names, so the best matches come first: when there are more than [limit], the rest is left out.
 */
@Dao
interface SearchDao {
    @Query(
        """SELECT movies.id, movies.name, movies.posterUrl AS imageUrl, movies.rating, movies.year,
        movies.categoryRemoteId FROM movies JOIN movies_fts ON movies.id = movies_fts.rowid
        WHERE movies_fts MATCH :query AND movies.playlistId = :playlistId
        ORDER BY CASE WHEN movies.sortName LIKE :start THEN 0 WHEN ' ' || movies.sortName LIKE :wordStart THEN 1
        ELSE 2 END, movies.rating DESC LIMIT :limit""",
    )
    suspend fun movies(playlistId: Long, query: String, start: String, wordStart: String, limit: Int): List<SearchRow>

    @Query(
        """SELECT series.id, series.name, series.posterUrl AS imageUrl, series.rating, series.year,
        series.categoryRemoteId FROM series JOIN series_fts ON series.id = series_fts.rowid
        WHERE series_fts MATCH :query AND series.playlistId = :playlistId
        ORDER BY CASE WHEN series.sortName LIKE :start THEN 0 WHEN ' ' || series.sortName LIKE :wordStart THEN 1
        ELSE 2 END, series.rating DESC LIMIT :limit""",
    )
    suspend fun series(playlistId: Long, query: String, start: String, wordStart: String, limit: Int): List<SearchRow>

    /** Channels keep no sort name: their own name is compared, without the accents removed. */
    @Query(
        """SELECT channels.id, channels.name, channels.logoUrl AS imageUrl, NULL AS rating, NULL AS year,
        channels.categoryRemoteId FROM channels JOIN channels_fts ON channels.id = channels_fts.rowid
        WHERE channels_fts MATCH :query AND channels.playlistId = :playlistId
        ORDER BY CASE WHEN channels.name LIKE :start THEN 0 WHEN ' ' || channels.name LIKE :wordStart THEN 1
        ELSE 2 END, channels.number, channels.id LIMIT :limit""",
    )
    suspend fun channels(playlistId: Long, query: String, start: String, wordStart: String, limit: Int): List<SearchRow>
}
