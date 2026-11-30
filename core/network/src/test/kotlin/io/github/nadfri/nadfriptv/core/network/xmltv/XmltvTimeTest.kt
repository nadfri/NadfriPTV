package io.github.nadfri.nadfriptv.core.network.xmltv

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class XmltvTimeTest {
    @Test
    fun `dates with an offset are converted to UTC`() {
        // 2026-11-30 18:00 in Paris (winter, +01:00) is 17:00 UTC.
        assertThat(XmltvTime.parse("20261130180000 +0100")).isEqualTo(1_796_058_000_000L)
        assertThat(XmltvTime.parse("20261130170000 +0000")).isEqualTo(1_796_058_000_000L)
        assertThat(XmltvTime.parse("20261130120000 -0500")).isEqualTo(1_796_058_000_000L)
    }

    @Test
    fun `missing seconds or offset are tolerated`() {
        assertThat(XmltvTime.parse("202611301700")).isEqualTo(1_796_058_000_000L)
        assertThat(XmltvTime.parse("20261130170000")).isEqualTo(1_796_058_000_000L)
        assertThat(XmltvTime.parse("19700101000000 +0000")).isEqualTo(0L)
        assertThat(XmltvTime.parse("20240229120000 +0000")).isEqualTo(1_709_208_000_000L)
    }

    @Test
    fun `anything else is not a date`() {
        assertThat(XmltvTime.parse(null)).isNull()
        assertThat(XmltvTime.parse("broken")).isNull()
        assertThat(XmltvTime.parse("20261330170000")).isNull()
        assertThat(XmltvTime.parse("20261130170000 CET")).isNull()
    }
}
