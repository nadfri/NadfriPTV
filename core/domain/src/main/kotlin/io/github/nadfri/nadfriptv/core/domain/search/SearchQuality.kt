package io.github.nadfri.nadfriptv.core.domain.search

import io.github.nadfri.nadfriptv.core.domain.title.TitleParts
import io.github.nadfri.nadfriptv.core.model.Quality

/**
 * The boxes of the « Qualité » filter, in their order on screen. HEVC has its own: it is a format, not a
 * resolution, and a title « TF1 HEVC » announces no resolution at all.
 */
enum class SearchQuality(val label: String) {
    UHD("4K"),
    FHD("FHD"),
    HEVC("HEVC"),
    HD("HD"),
    SD("SD"),
    ;

    companion object {
        /** « FHD et plus »: the shortcut of the panel. */
        val FHD_AND_UP: Set<SearchQuality> = setOf(UHD, FHD)

        fun of(parts: TitleParts): Set<SearchQuality> = of(parts.quality, parts.hevc)

        fun of(quality: Quality?, hevc: Boolean): Set<SearchQuality> =
            buildSet {
                when (quality) {
                    Quality.UHD -> add(UHD)
                    Quality.FHD -> add(FHD)
                    Quality.HD -> add(HD)
                    Quality.SD -> add(SD)
                    null -> Unit
                }
                if (hevc) add(HEVC)
            }
    }
}
