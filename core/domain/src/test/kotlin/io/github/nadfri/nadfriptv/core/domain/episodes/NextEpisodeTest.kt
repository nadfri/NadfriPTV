package io.github.nadfri.nadfriptv.core.domain.episodes

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** SPEC-UX § 5: next episode, across seasons. */
class NextEpisodeTest {
    private val episodes = listOf(EpisodeKey(3, 1), EpisodeKey(1, 2), EpisodeKey(1, 1), EpisodeKey(1, 3))

    @Test
    fun `spec 5 - goes to the next episode of the same season`() {
        assertThat(nextEpisode(episodes, EpisodeKey(1, 1)) { it }).isEqualTo(EpisodeKey(1, 2))
    }

    @Test
    fun `spec 5 - crosses to the next season, even with a gap in numbers`() {
        assertThat(nextEpisode(episodes, EpisodeKey(1, 3)) { it }).isEqualTo(EpisodeKey(3, 1))
    }

    @Test
    fun `nothing after the last episode or for an unknown one`() {
        assertThat(nextEpisode(episodes, EpisodeKey(3, 1)) { it }).isNull()
        assertThat(nextEpisode(episodes, EpisodeKey(9, 9)) { it }).isNull()
    }

    @Test
    fun `previous episode crosses seasons backwards`() {
        assertThat(previousEpisode(episodes, EpisodeKey(3, 1)) { it }).isEqualTo(EpisodeKey(1, 3))
        assertThat(previousEpisode(episodes, EpisodeKey(1, 1)) { it }).isNull()
    }
}
