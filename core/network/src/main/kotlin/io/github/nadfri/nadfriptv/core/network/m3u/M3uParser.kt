package io.github.nadfri.nadfriptv.core.network.m3u

import io.github.nadfri.nadfriptv.core.network.CatalogException
import okio.BufferedSource

/**
 * Reads an M3U / M3U8 playlist line by line, so a 50 000-entry file never sits in memory.
 * Handles a UTF-8 BOM, CRLF or CR line ends, `#EXTGRP`, and links without `#EXTINF`.
 * Throws [CatalogException.InvalidResponse] when the content is not a playlist at all (an HTML page…).
 */
object M3uParser {
    /** UTF-8 byte order mark, as a code so formatters cannot strip it. */
    private val BOM = Char(0xFEFF)

    fun parse(source: BufferedSource): Sequence<M3uEntry> =
        sequence {
            val state = ParserState()
            while (true) {
                val raw = source.readUtf8Line() ?: break
                val lines = if ('\r' in raw) raw.split('\r') else listOf(raw)
                for (line in lines) {
                    state.read(line.trimStart(BOM).trim())?.let { yield(it) }
                }
            }
            if (state.entries == 0 && !state.sawHeader) throw CatalogException.InvalidResponse()
        }

    private class ParserState {
        var sawHeader = false
        var entries = 0
        private var pending: ExtInf? = null
        private var group: String? = null

        fun read(line: String): M3uEntry? {
            when {
                line.isEmpty() -> Unit
                line.startsWith("#EXTM3U", ignoreCase = true) -> sawHeader = true
                line.startsWith("#EXTINF", ignoreCase = true) -> pending = ExtInfParser.parse(line)
                line.startsWith("#EXTGRP:", ignoreCase = true) -> group = line.substringAfter(':').trim()
                line.startsWith('#') -> Unit
                "://" in line -> return entry(line)
            }
            return null
        }

        private fun entry(url: String): M3uEntry {
            val info = pending
            val title = info?.title?.takeIf { it.isNotEmpty() } ?: url.substringAfterLast('/')
            val attributes = info?.attributes.orEmpty()
            val entry = M3uEntry(title, url, attributes, attributes["group-title"]?.takeIf { it.isNotBlank() } ?: group)
            pending = null
            group = null
            entries++
            return entry
        }
    }
}
