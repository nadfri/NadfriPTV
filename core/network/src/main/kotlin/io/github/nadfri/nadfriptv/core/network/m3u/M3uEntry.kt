package io.github.nadfri.nadfriptv.core.network.m3u

/** One stream of an M3U playlist: its `#EXTINF` title and attributes, and its link. */
data class M3uEntry(
    val title: String,
    val url: String,
    /** Attribute names are lower-case (`tvg-id`, `tvg-logo`, `group-title`…). */
    val attributes: Map<String, String>,
    /** `group-title`, or the `#EXTGRP` line when the attribute is missing. */
    val group: String?,
) {
    val tvgId get() = attribute("tvg-id")
    val tvgName get() = attribute("tvg-name")
    val tvgLogo get() = attribute("tvg-logo")
    val tvgChannelNumber get() = attribute("tvg-chno")?.toIntOrNull()

    private fun attribute(name: String) = attributes[name]?.takeIf { it.isNotBlank() }

    override fun toString() = "M3uEntry(title=$title, url=<hidden>, group=$group)"
}
