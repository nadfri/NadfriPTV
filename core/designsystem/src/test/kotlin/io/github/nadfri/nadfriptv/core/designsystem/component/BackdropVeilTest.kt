package io.github.nadfri.nadfriptv.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Color
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackdropVeilTest {
    private val black = Color.BLACK

    private fun poster(color: Int): Bitmap =
        Bitmap.createBitmap(24, 36, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

    @Test
    fun `the veiled poster is opaque, so the screen draws it without blending`() {
        val out = veiled(poster(Color.TRANSPARENT), black, 0.9f, 0.7f)

        assertThat(out.hasAlpha()).isFalse()
        assertThat(Color.alpha(out.getPixel(12, 18))).isEqualTo(255)
    }

    @Test
    fun `the veil is darker on the left, where the cards sit, than on the right`() {
        val out = veiled(poster(Color.WHITE), black, 0.9f, 0.7f)

        val left = Color.red(out.getPixel(0, 18))
        val right = Color.red(out.getPixel(23, 18))
        assertThat(left).isLessThan(right)
        // White under 90 % black on the left edge, 70 % black (with the gradient a bit inside) on the right.
        assertThat(left).isIn(20..35)
        assertThat(right).isIn(70..95)
    }
}
