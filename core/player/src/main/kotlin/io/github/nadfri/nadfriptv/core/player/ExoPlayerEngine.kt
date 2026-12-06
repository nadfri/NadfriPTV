package io.github.nadfri.nadfriptv.core.player

import android.content.Context
import android.os.Build
import android.os.Trace
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [PlayerEngine] on Media3 ExoPlayer. The ExoPlayer is created on the first [open] (main thread),
 * then kept: [stop] frees the decoders but not the player, so the next stream starts faster.
 */
@Singleton
internal class ExoPlayerEngine
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : PlayerEngine {
        private val mutableState = MutableStateFlow(PlayerState())
        override val state: StateFlow<PlayerState> = mutableState.asStateFlow()

        private val mutableSubtitles = MutableStateFlow("")
        override val subtitles: StateFlow<String> = mutableSubtitles.asStateFlow()

        private var exo: ExoPlayer? = null
        override val surfacePlayer: Player? get() = exo

        override val positionMs: Long get() = exo?.currentPosition ?: 0

        private val listener =
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    mutableState.value = PlayerStates.of(player, mutableState.value)
                }

                override fun onCues(cueGroup: CueGroup) {
                    mutableSubtitles.value = cueGroup.cues.mapNotNull { it.text?.toString() }.joinToString("\n")
                }

                override fun onRenderedFirstFrame() {
                    mutableState.value = mutableState.value.copy(hasStarted = true)
                    endZapTrace()
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                        // Live stream paused too long: jump back to the live edge.
                        exo?.run {
                            seekToDefaultPosition()
                            prepare()
                        }
                    }
                }
            }

        override fun open(url: String, startMs: Long, speed: Float, live: Boolean) {
            val player = exo ?: ExoPlayerFactory.create(context, listener).also { exo = it }
            mutableState.value = mutableState.value.copy(hasStarted = false)
            mutableSubtitles.value = ""
            TrackSelector.reset(player)
            val media =
                MediaItem
                    .Builder()
                    .setUri(url)
                    .setTag(if (live) LiveStreamTag else null)
                    .build()
            player.setMediaItem(media, if (live) C.TIME_UNSET else startMs)
            player.playbackParameters = PlaybackParameters(speed)
            player.prepare()
            player.playWhenReady = true
        }

        override fun play() {
            exo?.play()
        }

        override fun pause() {
            exo?.pause()
        }

        override fun seekTo(positionMs: Long) {
            exo?.seekTo(positionMs.coerceAtLeast(0))
        }

        override fun setSpeed(speed: Float) {
            exo?.playbackParameters = PlaybackParameters(speed)
        }

        override fun selectAudio(id: String) {
            exo?.let { TrackSelector.select(it, C.TRACK_TYPE_AUDIO, id) }
        }

        override fun selectSubtitles(id: String?) {
            val player = exo ?: return
            if (id == null) {
                TrackSelector.disable(player, C.TRACK_TYPE_TEXT)
                mutableSubtitles.value = ""
            } else {
                TrackSelector.select(player, C.TRACK_TYPE_TEXT, id)
            }
        }

        override fun selectVideo(id: String?) {
            val player = exo ?: return
            if (id == null) {
                TrackSelector.automatic(player, C.TRACK_TYPE_VIDEO)
            } else {
                TrackSelector.select(player, C.TRACK_TYPE_VIDEO, id)
            }
        }

        private var zapTraced = false

        override fun traceZap() {
            endZapTrace()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Trace.beginAsyncSection(PlayerEngine.ZAP_TRACE, ZAP_COOKIE)
                zapTraced = true
            }
        }

        private fun endZapTrace() {
            if (zapTraced && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Trace.endAsyncSection(PlayerEngine.ZAP_TRACE, ZAP_COOKIE)
            }
            zapTraced = false
        }

        override fun stop() {
            exo?.run {
                stop()
                clearMediaItems()
            }
            endZapTrace()
            mutableSubtitles.value = ""
            mutableState.value = PlayerState()
        }

        private companion object {
            const val ZAP_COOKIE = 1
        }
    }
