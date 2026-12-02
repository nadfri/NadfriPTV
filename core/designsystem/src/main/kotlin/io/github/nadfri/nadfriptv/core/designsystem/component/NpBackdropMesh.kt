package io.github.nadfri.nadfriptv.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Turns the tiny backdrop poster into a few colour blocks ([MESH_COLUMNS] × [MESH_ROWS]), each the
 * average of its part of the poster. Stretched over the screen, they blend into soft gradients in the
 * poster's colours, instead of the blurred blocks of the poster itself. Same cost for the GPU: still
 * one small opaque image.
 */
internal class BackdropMesh(
    private val saturation: Float,
    private val maxBrightness: Float,
) : Transformation() {
    override val cacheKey: String = "npBackdropMesh-$saturation-$maxBrightness"

    override suspend fun transform(
        input: Bitmap,
        size: Size,
    ): Bitmap = meshed(input, saturation, maxBrightness)
}

/**
 * The average colour of each block of [input], its saturation multiplied by [saturation] and its
 * brightness (HSV value) kept under [maxBrightness], so a white poster gives a grey, not a glare.
 */
internal fun meshed(
    input: Bitmap,
    saturation: Float,
    maxBrightness: Float,
): Bitmap {
    val pixels = IntArray(input.width * input.height)
    input.getPixels(pixels, 0, input.width, 0, 0, input.width, input.height)
    val output = createBitmap(MESH_COLUMNS, MESH_ROWS)
    val hsv = FloatArray(HSV_SIZE)
    for (row in 0 until MESH_ROWS) {
        for (column in 0 until MESH_COLUMNS) {
            Color.colorToHSV(blockAverage(pixels, input.width, input.height, column, row), hsv)
            hsv[SATURATION] = (hsv[SATURATION] * saturation).coerceAtMost(1f)
            hsv[BRIGHTNESS] = hsv[BRIGHTNESS].coerceAtMost(maxBrightness)
            output[column, row] = Color.HSVToColor(hsv)
        }
    }
    return output
}

private fun blockAverage(
    pixels: IntArray,
    width: Int,
    height: Int,
    column: Int,
    row: Int,
): Int {
    var red = 0L
    var green = 0L
    var blue = 0L
    var count = 0
    for (y in row * height / MESH_ROWS until (row + 1) * height / MESH_ROWS) {
        for (x in column * width / MESH_COLUMNS until (column + 1) * width / MESH_COLUMNS) {
            val color = pixels[y * width + x]
            red += Color.red(color)
            green += Color.green(color)
            blue += Color.blue(color)
            count++
        }
    }
    if (count == 0) return Color.BLACK
    return Color.rgb((red / count).toInt(), (green / count).toInt(), (blue / count).toInt())
}

internal const val MESH_COLUMNS = 3
internal const val MESH_ROWS = 4
private const val HSV_SIZE = 3
private const val SATURATION = 1
private const val BRIGHTNESS = 2
