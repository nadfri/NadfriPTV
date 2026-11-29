package io.github.nadfri.nadfriptv.core.database

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FtsQueryTest {
    @Test
    fun `each word becomes a prefix search`() {
        assertThat(FtsQuery.from("tele  fr")).isEqualTo("tele* fr*")
    }

    @Test
    fun `operators and quotes cannot break the query`() {
        assertThat(FtsQuery.from("\"canal+\" -sport OR (x*)")).isEqualTo("canal* sport* OR* x*")
    }

    @Test
    fun `nothing to search gives null`() {
        assertThat(FtsQuery.from("  -* ")).isNull()
    }
}
