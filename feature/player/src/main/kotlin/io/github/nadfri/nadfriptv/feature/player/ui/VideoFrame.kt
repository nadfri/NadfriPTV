package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import kotlin.math.max

/**
 * The video, sized by the format d'image. A SurfaceView (cheapest on old TV boxes) cannot be
 * scaled by a graphics layer, so it is given its exact size; « Zoom » overflows the screen.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun VideoFrame(
    player: Player?,
    aspect: AspectFormat,
    videoWidth: Int,
    videoHeight: Int,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val (width, height) =
            frameSize(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), videoWidth, videoHeight, aspect)
        with(density) {
            PlayerSurface(
                player = player,
                modifier = Modifier.requiredSize(width.toDp(), height.toDp()),
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
            )
        }
    }
}

private const val WIDE = 16f / 9f
private const val CLASSIC = 4f / 3f

/** Size of the picture in a [containerWidth] × [containerHeight] screen; 16:9 until the video size is known. */
internal fun frameSize(
    containerWidth: Float,
    containerHeight: Float,
    videoWidth: Int,
    videoHeight: Int,
    aspect: AspectFormat,
): Pair<Float, Float> {
    val videoRatio = if (videoWidth > 0 && videoHeight > 0) videoWidth.toFloat() / videoHeight else WIDE
    val containerRatio = containerWidth / containerHeight

    fun fit(ratio: Float) =
        if (ratio >
            containerRatio
        ) {
            containerWidth to containerWidth / ratio
        } else {
            containerHeight * ratio to containerHeight
        }
    return when (aspect) {
        AspectFormat.FIT -> fit(videoRatio)
        AspectFormat.FILL -> containerWidth to containerHeight
        // Covers the whole screen, cutting what overflows.
        AspectFormat.ZOOM -> max(containerWidth, containerHeight * videoRatio).let { it to it / videoRatio }
        AspectFormat.RATIO_16_9 -> fit(WIDE)
        AspectFormat.RATIO_4_3 -> fit(CLASSIC)
    }
}
