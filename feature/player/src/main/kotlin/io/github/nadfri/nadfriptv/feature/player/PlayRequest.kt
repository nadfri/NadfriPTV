package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.model.PlayStart

/** What to play, as the other screens ask for it. */
sealed interface PlayRequest {
    data class Movie(val movieId: Long, val start: PlayStart) : PlayRequest

    data class Episode(val seriesId: Long, val episodeId: Long, val start: PlayStart) : PlayRequest

    data class Channel(val channelId: Long) : PlayRequest
}

internal val PlayRequest.start: PlayStart
    get() =
        when (this) {
            is PlayRequest.Movie -> start
            is PlayRequest.Episode -> start
            is PlayRequest.Channel -> PlayStart.BEGINNING
        }
