package io.github.nadfri.nadfriptv.core.ui

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.domain.title.NewTitle
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import org.junit.Test

class PosterItemTest {
    private val now = 50 * NewTitle.WINDOW_MS

    @Test
    fun `the name gives the poster its quality and language, the title keeps neither`() {
        val poster = TestTitles.series(1, "EN ★ The Night Shift [4K]").toPoster()

        assertThat(poster.title).isEqualTo("The Night Shift")
        assertThat(poster.qualities).containsExactly("4K")
        assertThat(poster.language).isEqualTo("EN")
    }

    @Test
    fun `a name without markers gives no quality nor language`() {
        val poster = TestTitles.movie(1, "Silence radio").toPoster()

        assertThat(poster.qualities).isEmpty()
        assertThat(poster.language).isNull()
    }

    @Test
    fun `a film added this week is new in the grid, never under « Dans la même veine »`() {
        val recent = TestTitles.movie(1, "Silence radio").copy(addedAt = now - 1_000)
        val old = TestTitles.movie(2, "Ligne de fuite").copy(addedAt = now - NewTitle.WINDOW_MS)

        assertThat(recent.toPoster(now).isNew).isTrue()
        assertThat(old.toPoster(now).isNew).isFalse()
        assertThat(recent.toPoster().isNew).isFalse()
    }
}
