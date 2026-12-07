package io.github.nadfri.nadfriptv.core.testing.player

import androidx.media3.common.Player
import io.github.nadfri.nadfriptv.core.player.PlayerEngine
import io.github.nadfri.nadfriptv.core.player.PlayerState
import io.github.nadfri.nadfriptv.core.player.PlayerStatus
import kotlinx.coroutines.flow.MutableStateFlow

/** A player that plays nothing: tests set [state] and [positionMs] and read what was asked. */
class FakePlayerEngine : PlayerEngine {
    override val state = MutableStateFlow(PlayerState())
    override val subtitles = MutableStateFlow("")
    override val surfacePlayer: Player? = null
    override var positionMs: Long = 0

    data class Opened(val url: String, val startMs: Long, val speed: Float)

    val opened = mutableListOf<Opened>()
    var stopped = 0
        private set

    override fun open(url: String, startMs: Long, speed: Float, live: Boolean) {
        opened += Opened(url, startMs, speed)
        positionMs = startMs
        state.value = PlayerState(status = PlayerStatus.BUFFERING, speed = speed)
    }

    override fun play() {
        state.value = state.value.copy(playing = true)
    }

    override fun pause() {
        state.value = state.value.copy(playing = false)
    }

    /** Every position asked for, in order. */
    val seeks = mutableListOf<Long>()

    override fun seekTo(positionMs: Long) {
        seeks += positionMs
        this.positionMs = positionMs.coerceAtLeast(0)
    }

    override fun setSpeed(speed: Float) {
        state.value = state.value.copy(speed = speed)
    }

    override fun selectAudio(id: String) {
        state.value = state.value.copy(selectedAudioId = id)
    }

    override fun selectSubtitles(id: String?) {
        state.value = state.value.copy(selectedSubtitleId = id)
    }

    override fun selectVideo(id: String?) {
        state.value = state.value.copy(selectedVideoId = id)
    }

    var zaps = 0
        private set

    override fun traceZap() {
        zaps++
    }

    override fun stop() {
        stopped++
        state.value = PlayerState()
    }
}
