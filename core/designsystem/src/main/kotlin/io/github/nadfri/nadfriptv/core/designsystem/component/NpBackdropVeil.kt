package io.github.nadfri.nadfriptv.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Darkens the tiny backdrop poster in the bitmap itself, from [startAlpha] of [background] on the
 * left to [endAlpha] on the right, over an opaque [background] fill. The screen then paints one
 * opaque image instead of a poster plus a full-screen veil: on a small TV GPU every full-screen
 * layer costs several milliseconds, at every frame of every focus move.
 */
internal class BackdropVeil(
    private val background: Int,
    private val startAlpha: Float,
    private val endAlpha: Float,
) : Transformation() {
    override val cacheKey: String = "npBackdropVeil-$background-$startAlpha-$endAlpha"

    override suspend fun transform(
        input: Bitmap,
        size: Size,
    ): Bitmap = veiled(input, background, startAlpha, endAlpha)
}

internal fun veiled(
    input: Bitmap,
    background: Int,
    startAlpha: Float,
    endAlpha: Float,
): Bitmap {
    val output = createBitmap(input.width, input.height)
    val width = input.width.toFloat()
    Canvas(output).apply {
        drawColor(background)
        drawBitmap(input, 0f, 0f, null)
        val veil =
            Paint().apply {
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        width,
                        0f,
                        background.withAlpha(startAlpha),
                        background.withAlpha(endAlpha),
                        Shader.TileMode.CLAMP,
                    )
            }
        drawRect(0f, 0f, width, input.height.toFloat(), veil)
    }
    // Opaque: the GPU copies it without blending it with what lies below.
    output.setHasAlpha(false)
    return output
}

private fun Int.withAlpha(alpha: Float): Int = (this and RGB_MASK) or ((alpha * MAX_ALPHA).toInt() shl ALPHA_SHIFT)

private const val RGB_MASK = 0x00FFFFFF
private const val MAX_ALPHA = 255
private const val ALPHA_SHIFT = 24
