package io.github.nadfri.nadfriptv.core.datastore

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.core.model.PlayerDisplay
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.core.model.TrackChoice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlaybackSettingsDataSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.source() = PlaybackSettingsDataSource(folder.preferencesStore(backgroundScope, "playback"))

    @Test
    fun `nothing is remembered on a fresh install`() =
        runTest {
            val source = source()
            assertThat(source.speed("movie_1")).isNull()
            assertThat(source.tracks("movie_1")).isNull()
            assertThat(source.display.first()).isEqualTo(PlayerDisplay())
        }

    @Test
    fun `speed and tracks are kept per content`() =
        runTest {
            val source = source()
            source.setSpeed("series_4", 1.25f)
            source.setTracks("series_4", TrackChoice("en", "fr", subtitlesOff = false))
            source.setTracks("movie_9", TrackChoice("fr", null, subtitlesOff = true))

            assertThat(source.speed("series_4")).isEqualTo(1.25f)
            assertThat(source.speed("movie_9")).isNull()
            assertThat(source.tracks("series_4")).isEqualTo(TrackChoice("en", "fr", subtitlesOff = false))
            assertThat(source.tracks("movie_9")).isEqualTo(TrackChoice("fr", null, subtitlesOff = true))
        }

    @Test
    fun `a new choice of tracks clears the old subtitle language`() =
        runTest {
            val source = source()
            source.setTracks("movie_1", TrackChoice("en", "fr", subtitlesOff = false))
            source.setTracks("movie_1", TrackChoice("en", null, subtitlesOff = true))
            assertThat(source.tracks("movie_1")?.subtitleLanguage).isNull()
        }

    @Test
    fun `display options are stored`() =
        runTest {
            val source = source()
            source.setAspect(AspectFormat.ZOOM)
            source.setSubtitleSize(SubtitleSize.LARGE)
            assertThat(source.display.first()).isEqualTo(PlayerDisplay(AspectFormat.ZOOM, SubtitleSize.LARGE))
        }
}
