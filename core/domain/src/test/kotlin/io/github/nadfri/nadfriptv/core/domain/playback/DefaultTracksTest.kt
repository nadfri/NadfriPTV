package io.github.nadfri.nadfriptv.core.domain.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** SPEC-UX § 5, « Langues par défaut ». */
class DefaultTracksTest {
    private val english = MediaTrack("a1", "eng")
    private val french = MediaTrack("a2", "fra")
    private val subEnglish = MediaTrack("s1", "en")
    private val subFrench = MediaTrack("s2", "fre")

    @Test
    fun `spec 5 - audio in the app language when it exists`() {
        val selection = DefaultTracks.choose(listOf(english, french), listOf(subEnglish, subFrench), appLanguage = "fr")

        assertThat(selection).isEqualTo(TrackSelection(audio = french, subtitles = null))
    }

    @Test
    fun `spec 5 - French subtitles when the audio is in another language`() {
        val selection = DefaultTracks.choose(listOf(english), listOf(subEnglish, subFrench), appLanguage = "fr")

        assertThat(selection).isEqualTo(TrackSelection(audio = english, subtitles = subFrench))
    }

    @Test
    fun `spec 5 - no subtitles when none is in French`() {
        assertThat(DefaultTracks.choose(listOf(english), listOf(subEnglish), "fr").subtitles).isNull()
    }

    @Test
    fun `spec 5 - the user's own choice for the content wins`() {
        val remembered = RememberedTracks(audioLanguage = "en", subtitleLanguage = "en", subtitlesOff = false)

        val selection = DefaultTracks.choose(listOf(french, english), listOf(subFrench, subEnglish), "fr", remembered)

        assertThat(selection).isEqualTo(TrackSelection(english, subEnglish))
        assertThat(DefaultTracks.choose(listOf(english), listOf(subFrench), "fr", remembered.copy(subtitlesOff = true)))
            .isEqualTo(TrackSelection(english, null))
    }

    @Test
    fun `spec 5 - the app language comes first in track lists`() {
        assertThat(DefaultTracks.appLanguageFirst(listOf(english, MediaTrack("a3", "ara"), french), "fr").first())
            .isEqualTo(french)
    }

    @Test
    fun `understands two- and three-letter and regional language tags`() {
        listOf(
            "fr",
            "fra",
            "fre",
            "fr-FR",
            "FR_ca",
        ).forEach { assertThat(DefaultTracks.languageCode(it)).isEqualTo("fr") }
        assertThat(DefaultTracks.languageCode("ger")).isEqualTo("de")
        assertThat(DefaultTracks.languageCode("und")).isEqualTo("und")
        assertThat(DefaultTracks.languageCode(" ")).isNull()
    }

    @Test
    fun `tracks without language fall back to the first audio track`() {
        val unknown = MediaTrack("a0", null)

        assertThat(DefaultTracks.choose(listOf(unknown), emptyList(), "fr").audio).isEqualTo(unknown)
        assertThat(
            DefaultTracks.choose(emptyList(), listOf(subFrench), "fr"),
        ).isEqualTo(TrackSelection(null, subFrench))
    }
}
