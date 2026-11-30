package io.github.nadfri.nadfriptv.core.network.http

import io.github.nadfri.nadfriptv.core.network.CatalogException
import kotlinx.serialization.SerializationException
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.BufferedSource
import okio.ByteString.Companion.decodeHex
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream

private val UTF8_BOM = "efbbbf".decodeHex()
private val GZIP_MAGIC = "1f8b".decodeHex()

/** Blocking GET (call it on the IO dispatcher). The caller closes the returned response. */
internal fun OkHttpClient.open(url: HttpUrl): Response {
    val response = readingErrors { newCall(Request.Builder().url(url).build()).execute() }
    if (!response.isSuccessful) {
        response.close()
        throw CatalogException.HttpError(response.code)
    }
    return response
}

/**
 * Runs [block], which reads from the network or decodes a body, and turns low-level failures into
 * [CatalogException]s. Never wrap a Flow `emit` in it: downstream errors must pass through untouched.
 */
internal inline fun <T> readingErrors(block: () -> T): T =
    try {
        block()
    } catch (e: CatalogException) {
        throw e
    } catch (e: IOException) {
        throw CatalogException.ServerUnreachable(e)
    } catch (e: SerializationException) {
        throw CatalogException.InvalidResponse(e)
    } catch (e: IllegalArgumentException) {
        throw CatalogException.InvalidResponse(e)
    }

/** Drops a leading UTF-8 byte order mark, which some panels send and JSON decoders reject. */
internal fun BufferedSource.skipByteOrderMark() {
    if (rangeEquals(0, UTF8_BOM)) skip(UTF8_BOM.size.toLong())
}

/** True when the body, after blanks, starts with `[`. Peeks only: nothing is consumed. */
internal fun BufferedSource.startsWithJsonArray(): Boolean {
    val peek = peek()
    while (peek.request(1)) {
        val char = peek.readByte().toInt().toChar()
        if (!char.isWhitespace()) return char == '['
    }
    return false
}

/** The body as a stream, unzipped when the server sent a `.gz` file without saying so (common for guides). */
internal fun BufferedSource.unzippedStream(): InputStream =
    if (rangeEquals(0, GZIP_MAGIC)) GZIPInputStream(inputStream()) else inputStream()
