package io.github.nadfri.nadfriptv.feature.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.TimeZone

class LocalDayTest {
    private val paris = TimeZone.getTimeZone("GMT+01:00")
    private val day = 86_400_000L

    @Test
    fun `the day turns at local midnight, not at UTC midnight`() {
        val utcEvening = 20_000 * day + 22 * 3_600_000L + 30 * 60_000L // 22:30 UTC, 23:30 in Paris
        val utcLate = utcEvening + 60 * 60_000L // 23:30 UTC, 00:30 the next day in Paris

        assertThat(localDay(utcEvening, paris)).isEqualTo(20_000)
        assertThat(localDay(utcLate, paris)).isEqualTo(20_001)
        assertThat(localDay(utcLate, TimeZone.getTimeZone("UTC"))).isEqualTo(20_000)
    }
}
