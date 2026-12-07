package io.github.nadfri.nadfriptv.core.ui

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.testing.repository.TestTitles
import org.junit.Test

class PosterItemTest {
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
}
