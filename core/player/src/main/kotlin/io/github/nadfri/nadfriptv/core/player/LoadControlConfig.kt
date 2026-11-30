package io.github.nadfri.nadfriptv.core.player

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl

/**
 * Buffering sized for TV boxes with 1.5 to 2 GB of RAM. ExoPlayer's defaults keep up to 50 s and,
 * for video, up to ~130 MB of buffers on the Java heap: far past the 180 MB budget of the app.
 * A short start buffer also makes zapping faster (first picture after 1 s of data).
 */
@OptIn(UnstableApi::class)
internal object LoadControlConfig {
    const val MIN_BUFFER_MS = 15_000
    const val MAX_BUFFER_MS = 30_000
    const val BUFFER_FOR_PLAYBACK_MS = 1_000
    const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 2_500
    const val TARGET_BUFFER_BYTES = 32 * 1024 * 1024

    fun create(): LoadControl =
        DefaultLoadControl
            .Builder()
            .setBufferDurationsMs(
                MIN_BUFFER_MS,
                MAX_BUFFER_MS,
                BUFFER_FOR_PLAYBACK_MS,
                BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
            ).setTargetBufferBytes(TARGET_BUFFER_BYTES)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
}
