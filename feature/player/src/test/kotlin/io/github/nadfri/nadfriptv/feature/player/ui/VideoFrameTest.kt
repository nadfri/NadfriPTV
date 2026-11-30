package io.github.nadfri.nadfriptv.feature.player.ui

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import org.junit.Test

class VideoFrameTest {
    private fun size(aspect: AspectFormat, width: Int = 1440, height: Int = 1080) =
        frameSize(1920f, 1080f, width, height, aspect)

    @Test
    fun `fit keeps the whole 4-3 picture with bars on the sides`() {
        assertThat(size(AspectFormat.FIT)).isEqualTo(1440f to 1080f)
    }

    @Test
    fun `fill stretches, zoom covers the screen and cuts`() {
        assertThat(size(AspectFormat.FILL)).isEqualTo(1920f to 1080f)
        assertThat(size(AspectFormat.ZOOM)).isEqualTo(1920f to 1440f)
    }

    @Test
    fun `forced ratios ignore the stream`() {
        assertThat(size(AspectFormat.RATIO_16_9)).isEqualTo(1920f to 1080f)
        assertThat(size(AspectFormat.RATIO_4_3)).isEqualTo(1440f to 1080f)
    }

    @Test
    fun `a wide film gets bars above and below, 16-9 until the size is known`() {
        val (width, height) = size(AspectFormat.FIT, 2400, 1000)
        assertThat(width).isEqualTo(1920f)
        assertThat(height).isWithin(0.01f).of(800f)
        assertThat(size(AspectFormat.FIT, 0, 0)).isEqualTo(1920f to 1080f)
    }
}
