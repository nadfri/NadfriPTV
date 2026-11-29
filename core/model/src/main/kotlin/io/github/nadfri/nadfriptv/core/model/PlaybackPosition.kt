package io.github.nadfri.nadfriptv.core.model

/** Where the user stopped a movie or an episode, to resume it later. */
data class PlaybackPosition(
    val contentType: ContentType,
    val contentId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)
