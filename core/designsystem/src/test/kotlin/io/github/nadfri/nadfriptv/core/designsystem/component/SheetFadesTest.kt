package io.github.nadfri.nadfriptv.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Color
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SheetFadesTest {
    private val black = Color.BLACK
    private val screen = 1920f / 1080f

    private fun picture(width: Int, height: Int): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }

    @Test
    fun `the backdrop keeps its own resolution, opaque, so the screen copies it without blending`() {
        val out = sheetFaded(picture(1280, 720), black, screen)

        assertThat(out.width).isEqualTo(1280)
        assertThat(out.height).isEqualTo(720)
        assertThat(out.hasAlpha()).isFalse()
    }

    @Test
    fun `a picture of another shape is cropped to the screen, so the bottom fade is never cut off`() {
        val out = sheetFaded(picture(600, 900), black, screen)

        assertThat(out.width).isEqualTo(600)
        assertThat(out.height).isEqualTo(338)
        assertThat(Color.red(out.getPixel(300, 337))).isAtMost(10)
    }

    @Test
    fun `the left edge and the bottom fade into the background, the top right keeps the picture`() {
        val out = sheetFaded(picture(1280, 720), black, screen)

        assertThat(Color.red(out.getPixel(0, 100))).isAtMost(10)
        assertThat(Color.red(out.getPixel(1000, 719))).isAtMost(10)
        // White under the lightest veil (55 % of the background), above where the bottom fade starts.
        assertThat(Color.red(out.getPixel(1100, 100))).isIn(100..130)
    }
}
