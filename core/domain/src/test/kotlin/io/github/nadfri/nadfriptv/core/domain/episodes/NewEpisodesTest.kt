package io.github.nadfri.nadfriptv.core.domain.episodes

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** SPEC-UX § 4: « nouveaux épisodes » badges of followed series. */
class NewEpisodesTest {
    private fun keys(vararg pairs: Pair<Int, Int>) = pairs.map { (s, e) -> EpisodeKey(s, e) }.toSet()

    private val season1and2 = keys(1 to 1, 1 to 2, 2 to 1, 2 to 2, 2 to 3, 2 to 4)

    private fun badgeAfter(received: Set<EpisodeKey>) =
        NewEpisodes.detect(previous = null, known = season1and2, received = received, now = 0)?.badge

    @Test
    fun `spec 4 - one new episode shows its number`() {
        assertThat(badgeAfter(season1and2 + keys(2 to 5))).isEqualTo(NewEpisodesBadge.OneEpisode(EpisodeKey(2, 5)))
    }

    @Test
    fun `spec 4 - two to nine episodes show their count`() {
        assertThat(badgeAfter(season1and2 + keys(2 to 5, 2 to 6, 2 to 7))).isEqualTo(NewEpisodesBadge.Episodes(3))
    }

    @Test
    fun `spec 4 - ten or more episodes show their count too`() {
        val twelve = (5..16).map { EpisodeKey(2, it) }.toSet()

        assertThat(badgeAfter(season1and2 + twelve)).isEqualTo(NewEpisodesBadge.Episodes(12))
    }

    @Test
    fun `spec 4 - a new season wins over its episodes`() {
        assertThat(badgeAfter(season1and2 + keys(3 to 1, 3 to 2, 4 to 1))).isEqualTo(NewEpisodesBadge.NewSeason(4))
    }

    @Test
    fun `spec 4 - a new season plus an episode of a known season`() {
        assertThat(badgeAfter(season1and2 + keys(3 to 1, 2 to 5)))
            .isEqualTo(NewEpisodesBadge.NewSeasonAndEpisodes(season = 3, otherEpisodes = 1))
    }

    @Test
    fun `nothing new, or a series seen for the first time, gives no badge`() {
        assertThat(badgeAfter(season1and2)).isNull()
        assertThat(NewEpisodes.detect(null, known = emptySet(), received = season1and2, now = 0)).isNull()
    }

    @Test
    fun `spec 4 - the badge disappears when the episode is launched`() {
        val state = NewEpisodes.detect(null, season1and2, season1and2 + keys(2 to 5, 2 to 6), now = 0)!!

        val afterOne = state.afterLaunching(EpisodeKey(2, 5))

        assertThat(afterOne?.badge).isEqualTo(NewEpisodesBadge.OneEpisode(EpisodeKey(2, 6)))
        assertThat(afterOne?.afterLaunching(EpisodeKey(2, 6))).isNull()
    }

    @Test
    fun `spec 4 - the badge disappears after 14 days`() {
        val state = NewEpisodes.detect(null, season1and2, season1and2 + keys(2 to 5), now = 0)!!
        val fourteenDays = 14L * 24 * 60 * 60 * 1000

        assertThat(state.isExpired(fourteenDays - 1)).isFalse()
        assertThat(state.isExpired(fourteenDays)).isTrue()
        assertThat(NewEpisodes.detect(state, season1and2 + keys(2 to 5), season1and2 + keys(2 to 5), fourteenDays))
            .isNull()
    }

    @Test
    fun `new episodes add up across updates and keep the seasons known at first`() {
        val first = NewEpisodes.detect(null, season1and2, season1and2 + keys(3 to 1), now = 0)!!
        val known = season1and2 + keys(3 to 1)

        val second = NewEpisodes.detect(first, known, known + keys(2 to 5), now = 10)!!

        assertThat(second.episodes).isEqualTo(keys(3 to 1, 2 to 5))
        assertThat(second.badge).isEqualTo(NewEpisodesBadge.NewSeasonAndEpisodes(3, 1))
        assertThat(second.detectedAt).isEqualTo(10)
    }

    @Test
    fun `an episode removed by the provider leaves the badge`() {
        val state = NewEpisodes.detect(null, season1and2, season1and2 + keys(2 to 5, 2 to 6), now = 0)!!
        val known = season1and2 + keys(2 to 5, 2 to 6)

        val after = NewEpisodes.detect(state, known, known - EpisodeKey(2, 6), now = 1)

        assertThat(after?.badge).isEqualTo(NewEpisodesBadge.OneEpisode(EpisodeKey(2, 5)))
    }
}
