package io.github.nadfri.nadfriptv.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.createBitmap
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import kotlin.math.roundToInt

/**
 * The provider's backdrop behind a sheet, faded towards the background on the left (under the title)
 * and at the bottom (under the episodes) so the text stays readable. The fades are painted once into
 * the picture when it loads ([SheetFades]): the screen then draws one opaque image, where two
 * full-screen gradients redrawn at every frame cost the reference box 28 ms per frame. It fades in
 * when it arrives, at once with « animations réduites ». Nothing when the provider has none.
 */
@Composable
fun NpSheetBackdrop(
    url: String?,
    modifier: Modifier = Modifier,
) {
    if (url.isNullOrBlank()) return
    val context = LocalContext.current
    val background = NpTheme.colors.background.toArgb()
    val reduced = NpTheme.motion.reduced
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val request =
            remember(url, width, height, background, reduced) {
                ImageRequest
                    .Builder(context)
                    .data(url)
                    // Never decoded larger than the screen: a 4K backdrop would cost 33 MB.
                    .size(width, height)
                    .transformations(SheetFades(background, width.toFloat() / height))
                    .crossfade(if (reduced) 0 else FADE_IN_MS)
                    .build()
            }
        AsyncImage(
            request,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

/** Paints the sheet's two fades into the backdrop, cropped to the screen's [ratio] (width / height). */
internal class SheetFades(
    private val background: Int,
    private val ratio: Float,
) : Transformation() {
    override val cacheKey: String = "npSheetFades-$background-$ratio"

    override suspend fun transform(
        input: Bitmap,
        size: Size,
    ): Bitmap = sheetFaded(input, background, ratio)
}

/**
 * The picture cropped to [ratio] at its own resolution, with the fades over it. Not enlarged to the
 * screen: the GPU stretches it as it draws, as sharp, and the CPU paints 2 to 4 times fewer pixels
 * (0.1 s instead of 0.27 s for a 1280 × 720 backdrop on the reference box).
 */
internal fun sheetFaded(
    input: Bitmap,
    background: Int,
    ratio: Float,
): Bitmap {
    var width = input.width
    var height = (width / ratio).roundToInt()
    if (height > input.height) {
        height = input.height
        width = (height * ratio).roundToInt()
    }
    val left = (input.width - width) / 2
    val top = (input.height - height) / 2
    val output = createBitmap(width, height)
    Canvas(output).apply {
        drawBitmap(input, Rect(left, top, left + width, top + height), Rect(0, 0, width, height), null)
        val opaque = background or OPAQUE
        val soft = background.withAlpha(SIDE_ALPHA)
        val clear = background.withAlpha(0f)
        val w = width.toFloat()
        val h = height.toFloat()
        // Towards the title on the left; the right keeps a light veil.
        val side =
            LinearGradient(
                0f,
                0f,
                w,
                0f,
                intArrayOf(opaque, soft, soft),
                floatArrayOf(0f, SIDE_END, 1f),
                Shader.TileMode.CLAMP,
            )
        drawRect(0f, 0f, w, h, Paint().apply { shader = side })
        // Towards the episodes at the bottom; nothing to paint above where it starts.
        val bottomTop = h * BOTTOM_START
        val bottom = LinearGradient(0f, bottomTop, 0f, h, clear, opaque, Shader.TileMode.CLAMP)
        drawRect(0f, bottomTop, w, h, Paint().apply { shader = bottom })
    }
    // Opaque: the GPU copies it without blending it with what lies below.
    output.setHasAlpha(false)
    return output
}

private fun Int.withAlpha(alpha: Float): Int = (this and RGB_MASK) or ((alpha * MAX_ALPHA).roundToInt() shl ALPHA_SHIFT)

private const val FADE_IN_MS = 200

/** The side fade reaches its lightest veil at 70 % of the width… */
private const val SIDE_END = 0.7f

/** …where 55 % of the background remains. */
private const val SIDE_ALPHA = 0.55f

/** The bottom fade starts at 45 % of the height. */
private const val BOTTOM_START = 0.45f

private const val OPAQUE = 0xFF000000.toInt()
private const val RGB_MASK = 0x00FFFFFF
private const val MAX_ALPHA = 255
private const val ALPHA_SHIFT = 24
