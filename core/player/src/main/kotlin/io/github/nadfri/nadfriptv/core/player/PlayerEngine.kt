package io.github.nadfri.nadfriptv.core.player

import androidx.media3.common.Player
import kotlinx.coroutines.flow.StateFlow

/**
 * The built-in player. One instance for the whole app, reused from one stream to the next so
 * zapping never pays for creating a player again. An interface so screens are tested with a fake.
 */
interface PlayerEngine {
    companion object {
        /** Name of the trace section from a zap to its first frame. */
        const val ZAP_TRACE = "NpZap"
    }

    val state: StateFlow<PlayerState>

    /** Text of the subtitles to show now (empty when none), drawn by the screen at the chosen size. */
    val subtitles: StateFlow<String>

    /** What the video surface draws; null until a stream was opened (and in fakes). */
    val surfacePlayer: Player?

    val positionMs: Long

    /** Plays [url] from [startMs] (0 for live), at [speed]. Replaces what was playing. */
    fun open(url: String, startMs: Long, speed: Float, live: Boolean = false)

    fun play()

    fun pause()

    fun seekTo(positionMs: Long)

    fun setSpeed(speed: Float)

    fun selectAudio(id: String)

    /** Null turns subtitles off. */
    fun selectSubtitles(id: String?)

    /** Null goes back to the automatic quality. */
    fun selectVideo(id: String?)

    /**
     * Marks the start of a zap (next / previous channel or episode): the time until the next first
     * frame shows in system traces as [ZAP_TRACE], which the zapping benchmark measures.
     */
    fun traceZap()

    /** Stops and frees the decoders; the player stays ready for the next [open]. */
    fun stop()
}
