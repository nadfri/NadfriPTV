package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.domain.playback.SpeedScope
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.StreamLocator

/** A movie, an episode or a channel, ready to play, with what comes before and after it. */
internal data class Playable(
    val request: PlayRequest,
    val playlistId: Long,
    val type: ContentType,
    /** Movie, episode or channel id; positions of episodes are stored under [ContentType.SERIES]. */
    val contentId: Long,
    val title: String,
    val episode: EpisodeLabel?,
    val stream: StreamLocator,
    val durationHintMs: Long,
    val position: PlaybackPosition?,
    /** Speed and tracks are remembered per movie and per series; never for live TV. */
    val memory: SpeedScope?,
    val previous: PlayRequest?,
    val next: PlayRequest?,
    val nextEpisode: EpisodeLabel?,
    /** Quality variants of a live channel (channel id, quality); empty otherwise. */
    val variants: List<Pair<Long, Quality?>> = emptyList(),
    val channels: List<ChannelOption> = emptyList(),
) {
    val live: Boolean get() = type == ContentType.LIVE
}
