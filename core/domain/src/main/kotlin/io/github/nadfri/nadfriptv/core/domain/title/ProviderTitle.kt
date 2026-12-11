package io.github.nadfri.nadfriptv.core.domain.title

import io.github.nadfri.nadfriptv.core.domain.quality.NameParser
import io.github.nadfri.nadfriptv.core.model.Quality

/** A provider title cleaned for a sheet: « FR ★ I, Robot - 2004 [4K] » → « I, Robot », 2004, [FR, 4K]. */
data class TitleParts(
    val title: String,
    val year: Int?,
    /** Short labels shown as badges after the facts: language, then quality. */
    val badges: List<String>,
    /** Language announced by the name, in capitals (« EN »), or null. */
    val language: String? = null,
    /** Quality announced by the name, or null. */
    val quality: Quality? = null,
    /** The name announces HEVC (a format, kept apart from [quality]). */
    val hevc: Boolean = false,
)

/**
 * Providers pack the language, the year and the quality into their titles. A sheet shows the title
 * in large type, so it gets them back as facts and badges instead (docs/SPEC-UX.md, fiche film).
 */
object ProviderTitle {
    /** « FR ★ », « EN ✪ », « VIP ❖ »: a tag in capitals followed by a symbol. */
    private val symbolPrefix = Regex("""^\s*([A-Z]{2,3})\s*[^\p{L}\p{N}\s]+\s*""")

    /**
     * Tags that rank a title rather than say its language. Any other tag is kept as the provider writes
     * it, even an own code (« EAR », « TAR »): it still tells its titles apart.
     */
    private val notLanguages = setOf("VIP", "NEW", "TOP", "HOT", "ALL", "PPV", "XXX")

    /** « - 2004 », « (2004) », « [2004] » at the end; a bare « 2049 » may belong to the title. */
    private val yearSuffix = Regex("""\s*(?:[-–—:]\s*|[(\[]\s*)((?:19|20)\d{2})\s*[)\]]?\s*$""")
    private val episodeMarker = Regex("""(?i)^.*?\bS\d{1,2}\s*[ ._-]?\s*E\d{1,3}\b[\s\-–—:|.]*""")
    private const val MIN_YEAR = 1900
    private const val MAX_YEAR = 2099

    fun parse(name: String, knownYear: Int? = null): TitleParts {
        var rest = name
        var language: String? = null
        symbolPrefix.find(rest)?.let {
            language = it.groupValues[1].takeIf { tag -> tag !in notLanguages }
            rest = rest.removeRange(it.range)
        }
        val parsed = NameParser.parse(rest)
        rest = parsed.displayName
        var year = knownYear
        yearSuffix.find(rest)?.takeIf { it.range.first > 0 }?.let {
            year = year ?: it.groupValues[1].toInt().takeIf { y -> y in MIN_YEAR..MAX_YEAR }
            rest = rest.removeRange(it.range)
        }
        val tag = (language ?: parsed.language)?.uppercase()
        val badges = listOfNotNull(tag, parsed.quality?.let(::label))
        return TitleParts(rest.trim().ifEmpty { name.trim() }, year, badges, tag, parsed.quality, parsed.hevc)
    }

    /**
     * The title under a poster: « DE ★ Wir - 2019 [HD] » → « Wir ». A card is too narrow for the tags,
     * which the sheet shows as facts and badges.
     */
    fun card(name: String): String = parse(name).title

    /** « FR ★ Sweet Tooth - S01E01 - Out of the Deep Woods [4K] » → « Out of the Deep Woods ». */
    fun episode(name: String): String {
        val withoutMarker = episodeMarker.replace(name, "")
        return NameParser.parse(withoutMarker).displayName.ifBlank { parse(name).title }
    }

    /** « 4K », « FHD », « HD », « SD »: how a quality is written on a badge. */
    fun label(quality: Quality) =
        when (quality) {
            Quality.UHD -> "4K"
            else -> quality.name
        }
}
