package io.github.nadfri.nadfriptv.core.model

/** Where a movie or an episode starts when the user plays it. */
enum class PlayStart {
    /** From the beginning, whatever was watched before. */
    BEGINNING,

    /** Where the user stopped (the « Reprendre » button), or from the beginning when nothing was watched. */
    RESUME,

    /** The resume window (SPEC-UX screen 11) when there is a position to resume, otherwise from the beginning. */
    ASK,

    /** « Lire avec… » from a sheet: the choice of player first, then where the user stopped. */
    CHOOSE,
}

/** Format d'image of the built-in player (SPEC-UX § 5). */
enum class AspectFormat { FIT, FILL, ZOOM, RATIO_16_9, RATIO_4_3 }

/** Size of the subtitle text. */
enum class SubtitleSize { SMALL, MEDIUM, LARGE }

/** Audio and subtitles the user picked by hand for a content, applied first next time (SPEC-UX § 5). */
data class TrackChoice(val audioLanguage: String?, val subtitleLanguage: String?, val subtitlesOff: Boolean)

/** How the built-in player draws the picture and the subtitles, the same for every content. */
data class PlayerDisplay(
    val aspect: AspectFormat = AspectFormat.FIT,
    val subtitleSize: SubtitleSize = SubtitleSize.MEDIUM,
)
