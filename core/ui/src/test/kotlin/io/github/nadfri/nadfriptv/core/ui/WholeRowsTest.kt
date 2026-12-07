package io.github.nadfri.nadfriptv.core.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WholeRowsTest {
    private fun fit(availablePx: Int) = WholeRows.fit(availablePx, textsPx = 90, spacingPx = 32, posterPx = 360)

    @Test
    fun `two full rows that do not fit shrink the posters until they do`() {
        val rows = fit(availablePx = 860)

        assertThat(rows.rows).isEqualTo(2)
        assertThat(rows.cardPx).isEqualTo(414)
        assertThat(rows.posterPx).isEqualTo(324)
        assertThat(rows.gridPx).isAtMost(860)
    }

    @Test
    fun `room for three rows keeps the posters at full size and cuts the grid after the third`() {
        val rows = fit(availablePx = 1500)

        assertThat(rows.rows).isEqualTo(3)
        assertThat(rows.posterPx).isEqualTo(360)
        assertThat(rows.gridPx).isEqualTo(3 * 450 + 2 * 32)
    }

    @Test
    fun `the grid is exactly its rows, so the next row starts past its edge`() {
        val rows = fit(availablePx = 861)

        assertThat(rows.gridPx).isEqualTo(rows.rows * rows.cardPx + (rows.rows - 1) * 32)
    }
}
