package io.github.nadfri.nadfriptv.core.player

/** What the player is doing, as the screen shows it. Positions are read on demand ([PlayerEngine.positionMs]). */
data class PlayerState(
    val status: PlayerStatus = PlayerStatus.IDLE,
    val playing: Boolean = false,
    /** Stays true through stalls and seeks once the current stream has shown a frame or played audio only. */
    val hasStarted: Boolean = false,
    /** 0 while unknown, and for live streams. */
    val durationMs: Long = 0,
    val live: Boolean = false,
    val speed: Float = 1f,
    val audioTracks: List<AudioTrack> = emptyList(),
    val subtitleTracks: List<SubtitleTrack> = emptyList(),
    val videoTracks: List<VideoTrack> = emptyList(),
    val selectedAudioId: String? = null,
    /** Null when subtitles are off. */
    val selectedSubtitleId: String? = null,
    /** Null lets the player pick the quality (« Auto »). */
    val selectedVideoId: String? = null,
    /** Size of the picture being shown, in pixels (0 while unknown), already corrected for non-square pixels. */
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val error: PlayerError? = null,
    /** HTTP status the server answered when it refused the stream (503, 403…), shown to help understand why. */
    val httpCode: Int? = null,
)

enum class PlayerStatus { IDLE, BUFFERING, READY, ENDED, ERROR }

enum class PlayerError {
    /** The server cannot be reached (no answer, timeout). */
    NETWORK,

    /** The server answered with an HTTP error: account busy elsewhere, content gone… */
    REFUSED,

    /** The device cannot decode the stream (codec, format). */
    UNSUPPORTED,
    OTHER,
}

data class AudioTrack(val id: String, val language: String?, val label: String?, val channelCount: Int?)

data class SubtitleTrack(val id: String, val language: String?, val label: String?, val hearingImpaired: Boolean)

data class VideoTrack(val id: String, val width: Int, val height: Int, val bitrate: Int?)
