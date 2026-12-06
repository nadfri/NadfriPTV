package io.github.nadfri.nadfriptv.core.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.upstream.DefaultAllocator

/**
 * Buffering sized for TV boxes with 1.5 to 2 GB of RAM. ExoPlayer's defaults keep up to 50 s and,
 * for video, up to ~130 MB of buffers on the Java heap: far past the 180 MB budget of the app.
 * Live channels use a shorter initial buffer than on-demand playback.
 */
@OptIn(UnstableApi::class)
internal object LoadControlConfig {
    const val MIN_BUFFER_MS = 15_000
    const val MAX_BUFFER_MS = 30_000
    const val BUFFER_FOR_PLAYBACK_MS = 1_000
    const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 2_500
    const val TARGET_BUFFER_BYTES = 32 * 1024 * 1024

    fun create(): LoadControl = LiveStartLoadControl()
}

internal object LiveStreamTag

@OptIn(UnstableApi::class)
private class LiveStartLoadControl :
    DefaultLoadControl(
        DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE),
        LoadControlConfig.MIN_BUFFER_MS,
        LoadControlConfig.MIN_BUFFER_MS,
        LoadControlConfig.MAX_BUFFER_MS,
        LoadControlConfig.MAX_BUFFER_MS,
        LoadControlConfig.BUFFER_FOR_PLAYBACK_MS,
        LoadControlConfig.BUFFER_FOR_PLAYBACK_MS,
        LoadControlConfig.BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
        LoadControlConfig.BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
        LoadControlConfig.TARGET_BUFFER_BYTES,
        false,
        false,
        DEFAULT_BACK_BUFFER_DURATION_MS,
        DEFAULT_RETAIN_BACK_BUFFER_FROM_KEYFRAME,
    ) {
    private val period = Timeline.Period()
    private val window = Timeline.Window()

    override fun shouldStartPlayback(parameters: LoadControl.Parameters): Boolean =
        super.shouldStartPlayback(parameters) ||
            (
                !parameters.rebuffering &&
                    parameters.bufferedDurationUs >= LIVE_START_US * parameters.playbackSpeed &&
                    isLive(parameters)
            )

    private fun isLive(parameters: LoadControl.Parameters): Boolean {
        val timeline = parameters.timeline
        val index = timeline.getIndexOfPeriod(parameters.mediaPeriodId.periodUid)
        if (index < 0) return false
        val windowIndex = timeline.getPeriod(index, period).windowIndex
        val media = timeline.getWindow(windowIndex, window).mediaItem
        return media.localConfiguration?.tag === LiveStreamTag
    }

    private companion object {
        const val LIVE_START_US = 500_000L
    }
}
