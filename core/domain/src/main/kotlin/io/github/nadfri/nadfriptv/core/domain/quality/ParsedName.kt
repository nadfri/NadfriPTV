package io.github.nadfri.nadfriptv.core.domain.quality

import io.github.nadfri.nadfriptv.core.model.Quality

/**
 * A provider name split into its text without markers and the quality and language it announces:
 * "FR | TF1 FHD" shows as "TF1", in FHD, in French.
 */
data class ParsedName(
    /** Name without quality, codec or language markers. */
    val displayName: String,
    /** Quality announced by the name, or null when it says nothing. */
    val quality: Quality?,
    /** Language tag found in the name (`fr`, `uk`…), lower case, or null. */
    val language: String?,
    /** The name announces HEVC (H.265): a format, not a resolution, kept apart from [quality]. */
    val hevc: Boolean = false,
)

/**
 * Reads quality and language markers in provider names (SPEC-UX § 8): `SD`, `HD`, `FHD`, `UHD`, `4K`,
 * `720p`, `1080p`, `HEVC`, `H265`, superscript `ᴴᴰ`, in brackets or not; `FR:`, `|FR|`, `FR |`, `[FR]`.
 */
object NameParser {
    private val qualityTokens =
        listOf(
            Quality.UHD to """UHD|4K|2160[PI]?|ᵁᴴᴰ|ULTRA\s?HD""",
            Quality.FHD to """FHD|FULL\s?HD|1080[PI]?|ᶠᴴᴰ""",
            Quality.HD to """HD\+?|720[PI]?|ᴴᴰ""",
            Quality.SD to """SD|480[PI]?|576[PI]?|ˢᴰ""",
        ).map { (quality, pattern) -> quality to marker(pattern) }

    private val codecTokens = marker("""HEVC|H\.?26[45]|X26[45]|AVC""")
    private val hevcTokens = marker("""HEVC|H\.?265|X265""")
    private val leadingLanguage = Regex("""^\s*[|\[(]?\s*([A-Z]{2})\s*[|\]):]+\s*-?\s*""")
    private val pipedLanguage = Regex("""\|\s*([A-Z]{2,3})\s*\|""")

    /**
     * « [FR] », but not « [HD] » or « [SD] », which are qualities, nor « [VF] » or « [VO] », versions
     * that set two categories apart (« ANIME » and « ANIME [VF] »).
     */
    private val bracketedLanguage = Regex("""[\[(]\s*(?!HD|SD|4K|VF|VO)([A-Z]{2})\s*[\])]""")
    private val emptyBrackets = Regex("""[\[(]\s*[\])]""")
    private val spaces = Regex("""\s{2,}""")
    private val edgeSeparators = charArrayOf(' ', '|', '-', ':', '_', '.', '/')

    /**
     * A marker in brackets anywhere (« FILMS[HD] »), or standing alone: not part of a longer word
     * ("HDTV", "SDR" are left untouched).
     */
    private fun marker(alternatives: String) =
        Regex(
            """(?i)[\[(]\s*(?:$alternatives)\s*[\])]|(?<![\p{L}\p{N}])(?:$alternatives)(?![\p{L}\p{N}])""",
        )

    fun parse(name: String): ParsedName {
        var rest = name
        var language: String? = null
        for (pattern in listOf(leadingLanguage, pipedLanguage, bracketedLanguage)) {
            pattern.find(rest)?.let { match ->
                language = language ?: match.groupValues[1].lowercase()
                rest = rest.removeRange(match.range).let { if (match.range.first == 0) it else "$it " }
            }
        }
        var quality: Quality? = null
        for ((tier, pattern) in qualityTokens) {
            if (pattern.containsMatchIn(rest)) quality = maxOf(quality ?: tier, tier)
            rest = rest.replace(pattern, " ")
        }
        val hevc = hevcTokens.containsMatchIn(rest)
        rest = rest.replace(codecTokens, " ").replace(emptyBrackets, " ")
        val display = rest.replace(spaces, " ").trim(*edgeSeparators).ifEmpty { name.trim() }
        return ParsedName(display, quality, language, hevc)
    }
}
