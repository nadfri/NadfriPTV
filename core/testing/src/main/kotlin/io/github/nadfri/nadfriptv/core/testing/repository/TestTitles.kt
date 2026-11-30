package io.github.nadfri.nadfriptv.core.testing.repository

import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.Movie
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Series
import io.github.nadfri.nadfriptv.core.model.StreamLocator

/** Invented titles for screen tests; links point at `example.test`. */
object TestTitles {
    fun category(type: ContentType, remoteId: String, name: String, position: Int = 0) =
        Category(remoteId.toLong(), FakeBrowseRepository.PLAYLIST_ID, type, remoteId, name, position)

    fun movie(id: Long, name: String, category: String? = "1", rating: Float? = null, year: Int? = null) =
        Movie(
            id = id,
            playlistId = FakeBrowseRepository.PLAYLIST_ID,
            name = name,
            categoryRemoteId = category,
            posterUrl = null,
            rating = rating,
            year = year,
            addedAt = id,
            stream = StreamLocator.Direct("http://example.test/movie/$id.mkv"),
        )

    fun series(id: Long, name: String, category: String? = "1", rating: Float? = null, year: Int? = null) =
        Series(id, FakeBrowseRepository.PLAYLIST_ID, name, category, null, rating, year, lastModifiedAt = id)

    fun episode(id: Long, seriesId: Long, season: Int, number: Int, title: String = "Épisode $number") =
        Episode(
            id = id,
            seriesId = seriesId,
            season = season,
            number = number,
            title = title,
            durationSeconds = EPISODE_SECONDS,
            plot = null,
            stream = StreamLocator.Direct("http://example.test/episode/$id.mkv"),
        )

    fun channel(id: Long, name: String, category: String = "1") =
        Channel(
            id = id,
            playlistId = FakeBrowseRepository.PLAYLIST_ID,
            name = name,
            number = id.toInt(),
            logoUrl = null,
            categoryRemoteId = category,
            epgChannelId = null,
            stream = StreamLocator.Xtream(id.toString(), "ts"),
        )

    fun position(type: ContentType, contentId: Long, positionMs: Long, durationMs: Long, updatedAt: Long = 1) =
        PlaybackPosition(type, contentId, positionMs, durationMs, updatedAt)

    private const val EPISODE_SECONDS = 50 * 60
}
