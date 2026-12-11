package io.github.nadfri.nadfriptv.core.network.xtream

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class YoutubeIdTest {
    @Test
    fun `a bare id stays as it is`() {
        assertThat(" r1qYBuBrBWg ".toYoutubeId()).isEqualTo("r1qYBuBrBWg")
    }

    @Test
    fun `the id is taken out of every kind of YouTube link`() {
        val links =
            listOf(
                "https://www.youtube.com/watch?v=r1qYBuBrBWg",
                "http://youtube.com/watch?feature=share&v=r1qYBuBrBWg&t=5",
                "https://m.youtube.com/watch?v=r1qYBuBrBWg",
                "https://youtu.be/r1qYBuBrBWg?si=abc",
                "https://www.youtube.com/embed/r1qYBuBrBWg",
                "www.youtube.com/shorts/r1qYBuBrBWg",
            )

        assertThat(links.map { it.toYoutubeId() }).containsExactlyElementsIn(List(links.size) { "r1qYBuBrBWg" })
    }

    @Test
    fun `nothing usable gives no id`() {
        val values = listOf(null, "", "  ", "https://vimeo.com/123", "https://www.youtube.com/watch", "pas un id")

        assertThat(values.map { it.toYoutubeId() }).containsExactlyElementsIn(List(values.size) { null })
    }
}
