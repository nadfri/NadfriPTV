package io.github.nadfri.nadfriptv.navigation

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.feature.home.HomeTarget
import org.junit.Test

class HomePlayStackTest {
    @Test
    fun `continuing an episode from Home puts its series sheet under the player`() {
        assertThat(HomeTarget.Episode(seriesId = 7, episodeId = 72).playStack(fromStart = false))
            .containsExactly(SeriesSheetRoute(7), PlayerRoute(PlayKind.EPISODE, 72, 7, PlayStart.RESUME))
            .inOrder()
    }

    @Test
    fun `continuing a movie from Home puts its sheet under the player`() {
        assertThat(HomeTarget.Movie(1).playStack(fromStart = true))
            .containsExactly(MovieSheetRoute(1), PlayerRoute(PlayKind.MOVIE, 1, start = PlayStart.BEGINNING))
            .inOrder()
    }

    @Test
    fun `a series card without an episode opens its sheet only`() {
        assertThat(HomeTarget.Series(7).playStack(fromStart = false)).containsExactly(SeriesSheetRoute(7))
    }
}
