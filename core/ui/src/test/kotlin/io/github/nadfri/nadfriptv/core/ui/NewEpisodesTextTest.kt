package io.github.nadfri.nadfriptv.core.ui

import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.domain.episodes.EpisodeKey
import io.github.nadfri.nadfriptv.core.domain.episodes.NewEpisodesBadge
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class NewEpisodesTextTest {
    private val resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    @Test
    fun `each badge says what SPEC-UX § 4 says`() {
        val texts =
            listOf(
                NewEpisodesBadge.OneEpisode(EpisodeKey(2, 5)),
                NewEpisodesBadge.Episodes(3),
                NewEpisodesBadge.NewSeason(4),
                NewEpisodesBadge.NewSeasonAndEpisodes(3, 1),
                NewEpisodesBadge.NewSeasonAndEpisodes(3, 2),
            ).map { it.text(resources) }

        assertThat(texts)
            .containsExactly(
                "É5 disponible",
                "3 nouveaux épisodes",
                "Saison 4 disponible",
                "Saison 3 + 1 épisode",
                "Saison 3 + 2 épisodes",
            ).inOrder()
    }
}
