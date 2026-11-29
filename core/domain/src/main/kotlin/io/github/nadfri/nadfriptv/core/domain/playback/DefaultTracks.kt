package io.github.nadfri.nadfriptv.core.domain.playback

import java.util.Locale

/** An audio or subtitle track as the player lists it. */
data class MediaTrack(val id: String, val language: String?)

/** Tracks to select; a null subtitle means "off". */
data class TrackSelection(val audio: MediaTrack?, val subtitles: MediaTrack?)

/** What the user picked by hand for a content, remembered and applied first (SPEC-UX § 5). */
data class RememberedTracks(val audioLanguage: String?, val subtitleLanguage: String?, val subtitlesOff: Boolean)

/**
 * Default audio and subtitles (SPEC-UX § 5, « Langues par défaut »):
 * audio in the app language when there is one; French subtitles (the app language) when the audio is
 * in another language; otherwise none. Manual choices win.
 */
object DefaultTracks {
    fun choose(
        audio: List<MediaTrack>,
        subtitles: List<MediaTrack>,
        appLanguage: String,
        remembered: RememberedTracks? = null,
    ): TrackSelection {
        val app = languageCode(appLanguage)
        val chosenAudio =
            remembered?.audioLanguage?.let { lang -> audio.firstInLanguage(lang) }
                ?: audio.firstInLanguage(app)
                ?: audio.firstOrNull()
        val chosenSubtitles =
            when {
                remembered?.subtitlesOff == true -> null
                remembered?.subtitleLanguage != null -> subtitles.firstInLanguage(remembered.subtitleLanguage)
                chosenAudio != null && languageCode(chosenAudio.language) == app -> null
                else -> subtitles.firstInLanguage(app)
            }
        return TrackSelection(chosenAudio, chosenSubtitles)
    }

    /** Track lists put the app language first, the rest in the player's order. */
    fun appLanguageFirst(tracks: List<MediaTrack>, appLanguage: String): List<MediaTrack> {
        val app = languageCode(appLanguage)
        return tracks.sortedBy { if (languageCode(it.language) == app) 0 else 1 }
    }

    private fun List<MediaTrack>.firstInLanguage(language: String?): MediaTrack? {
        val wanted = languageCode(language) ?: return null
        return firstOrNull { languageCode(it.language) == wanted }
    }

    /** Three-letter codes (ISO 639-2), as Matroska and HLS often give them. */
    private const val ISO_639_2_LENGTH = 3

    private val bibliographicCodes = mapOf("fre" to "fr", "ger" to "de", "dut" to "nl", "chi" to "zh", "per" to "fa")
    private val iso3ToIso1 by lazy {
        Locale.getISOLanguages().associateBy { Locale.forLanguageTag(it).isO3Language }
    }

    /** `fr`, `fra`, `fre`, `fr-FR` and `fr_CA` all give `fr`; unknown values are kept lower-cased. */
    fun languageCode(tag: String?): String? {
        val base =
            tag
                ?.trim()
                ?.lowercase()
                ?.substringBefore('-')
                ?.substringBefore('_')
                ?.takeIf { it.isNotEmpty() }
        return when {
            base == null -> null
            base.length == ISO_639_2_LENGTH -> bibliographicCodes[base] ?: iso3ToIso1[base] ?: base
            else -> base
        }
    }
}
