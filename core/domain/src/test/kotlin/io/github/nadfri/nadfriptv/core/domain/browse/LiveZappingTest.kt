package io.github.nadfri.nadfriptv.core.domain.browse

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LiveZappingTest {
    private val channels = listOf("TF1", "France 2", "Arte")

    @Test
    fun `next and previous wrap around the list`() {
        assertThat(LiveZapping.neighbor(channels, "France 2", 1)).isEqualTo("Arte")
        assertThat(LiveZapping.neighbor(channels, "Arte", 1)).isEqualTo("TF1")
        assertThat(LiveZapping.neighbor(channels, "TF1", -1)).isEqualTo("Arte")
    }

    @Test
    fun `nothing to zap to alone or outside the list`() {
        assertThat(LiveZapping.neighbor(listOf("TF1"), "TF1", 1)).isNull()
        assertThat(LiveZapping.neighbor(channels, "M6", 1)).isNull()
    }
}
