package io.github.nadfri.nadfriptv.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class StableHashTest {
    @Test
    fun `matches the FNV-1a 64 reference values`() {
        assertThat("".stableHash64()).isEqualTo(-0x340d631b7bdddcdbL)
        assertThat("a".stableKey()).isEqualTo("af63dc4c8601ec8c")
    }

    @Test
    fun `different links give different keys of fixed length`() {
        val first = "http://example.test/live/1.ts".stableKey()
        val second = "http://example.test/live/2.ts".stableKey()

        assertThat(first).isNotEqualTo(second)
        assertThat(first).hasLength(16)
    }
}
