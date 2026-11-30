package io.github.nadfri.nadfriptv.core.network.xmltv

import android.util.Xml
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.network.http.readingErrors
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import java.io.InputStream

/**
 * Reads the `<programme>` elements of an XMLTV guide as a stream: a guide of several hundred MB is
 * never held in memory, and programmes [keep] refuses (unknown channel, outside the window) are
 * skipped before their texts are even read.
 */
internal class XmltvParser(
    private val keep: (epgChannelId: String, startAt: Long, endAt: Long) -> Boolean,
) {
    fun programs(input: InputStream): Sequence<EpgProgram> =
        sequence {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(input, null)
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG && parser.name == "programme") {
                    readProgramme(parser)?.let { yield(it) }
                }
            }
        }

    private fun readProgramme(parser: XmlPullParser): EpgProgram? {
        val channel = parser.getAttributeValue(null, "channel")?.trim().orEmpty()
        val start = XmltvTime.parse(parser.getAttributeValue(null, "start"))
        val stop = XmltvTime.parse(parser.getAttributeValue(null, "stop"))
        val wanted = channel.isNotEmpty() && start != null && stop != null && stop > start
        if (!wanted || !keep(channel, start, stop)) {
            skip(parser)
            return null
        }
        val texts = readTexts(parser)
        return texts.title?.let { EpgProgram(channel, start, stop, it, texts.description) }
    }

    private class Texts(var title: String? = null, var description: String? = null)

    /** The first title and description of the programme the parser is in, up to its end tag. */
    private fun readTexts(parser: XmlPullParser): Texts {
        val texts = Texts()
        val depth = parser.depth
        while (!(parser.next() == XmlPullParser.END_TAG && parser.depth == depth)) {
            if (parser.eventType != XmlPullParser.START_TAG) continue
            when (parser.name) {
                "title" -> texts.title = texts.title ?: parser.nextText().trim().ifEmpty { null }
                "desc" -> texts.description = texts.description ?: parser.nextText().trim().ifEmpty { null }
                else -> skip(parser)
            }
        }
        return texts
    }

    /** Skips the element the parser is on, children included. */
    private fun skip(parser: XmlPullParser) {
        var depth = 1
        while (depth > 0) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.END_DOCUMENT -> return
            }
        }
    }
}

/** Like `readingErrors`, plus malformed XML reported as an invalid response. */
internal inline fun <T> readingGuide(block: () -> T): T =
    try {
        readingErrors(block)
    } catch (e: XmlPullParserException) {
        throw CatalogException.InvalidResponse(e)
    }
