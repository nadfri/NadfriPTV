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
        assertThat(poster.year).isNull()
    }

    @Test
    fun `posters keep the catalogue year or recover it from the title`() {
        val film = TestTitles.movie(1, "Silence radio (2021)").toPoster()
        val series = TestTitles.series(2, "Les Veilleurs - 2019 [HD]", year = 2020).toPoster()

        assertThat(film.title).isEqualTo("Silence radio")
        assertThat(film.year).isEqualTo(2021)
        assertThat(series.title).isEqualTo("Les Veilleurs")
        assertThat(series.year).isEqualTo(2020)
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
