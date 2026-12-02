package io.github.nadfri.nadfriptv.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Color
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackdropMeshTest {
    private fun poster(
        top: Int,
        bottom: Int = top,
    ): Bitmap =
        Bitmap.createBitmap(24, 36, Bitmap.Config.ARGB_8888).apply {
            for (y in 0 until height) for (x in 0 until width) setPixel(x, y, if (y < height / 2) top else bottom)
        }

    @Test
    fun `a white poster gives a grey backdrop, not a glare`() {
        val out = meshed(poster(Color.WHITE), saturation = 1.5f, maxBrightness = 0.55f)

        val grey = out.getPixel(1, 1)
        assertThat(Color.red(grey)).isAtMost(141)
        assertThat(Color.red(grey)).isEqualTo(Color.blue(grey))
    }

    @Test
    fun `each block keeps the colour of its part of the poster`() {
        val out = meshed(poster(Color.RED, Color.BLUE), saturation = 1f, maxBrightness = 1f)

        assertThat(out.width).isEqualTo(MESH_COLUMNS)
        assertThat(out.height).isEqualTo(MESH_ROWS)
        assertThat(out.getPixel(0, 0)).isEqualTo(Color.RED)
        assertThat(out.getPixel(2, MESH_ROWS - 1)).isEqualTo(Color.BLUE)
    }

    @Test
    fun `dull colours come out more vivid`() {
        val dull = Color.rgb(160, 120, 120)
        val out = meshed(poster(dull), saturation = 1.5f, maxBrightness = 1f)

        val before = FloatArray(3).also { Color.colorToHSV(dull, it) }
        val after = FloatArray(3).also { Color.colorToHSV(out.getPixel(1, 1), it) }
        assertThat(after[1]).isGreaterThan(before[1])
    }
}
