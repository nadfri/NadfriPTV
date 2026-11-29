package io.github.nadfri.nadfriptv.core.network.m3u

import dagger.Lazy
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.network.http.open
import io.github.nadfri.nadfriptv.core.network.http.readingErrors
import io.github.nadfri.nadfriptv.core.network.xtream.CATALOG_BATCH_SIZE
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okio.BufferedSource
import okio.buffer
import okio.source
import java.io.InputStream
import javax.inject.Inject

/** Downloads or opens an M3U playlist and emits its sorted entries in batches, as they are read. */
class M3uClient
    @Inject
    constructor(
        // Built on first use, on the IO dispatcher: creating it sets up TLS (close to a second on an
        // old TV), which must never happen on the main thread while a screen opens.
        private val http: Lazy<OkHttpClient>,
        private val dispatchers: AppDispatchers,
    ) {
        fun download(url: String): Flow<List<M3uItem>> =
            flow {
                val httpUrl = url.trim().toHttpUrlOrNull() ?: throw CatalogException.InvalidAddress()
                http.get().open(httpUrl).use { response -> emitBatches(response.body.source()) }
            }.flowOn(dispatchers.io)

        /** Reads a local file; [open] is called on the IO dispatcher. */
        fun read(open: () -> InputStream): Flow<List<M3uItem>> =
            flow {
                val stream = readingErrors(open)
                stream.source().buffer().use { emitBatches(it) }
            }.flowOn(dispatchers.io)

        private suspend fun FlowCollector<List<M3uItem>>.emitBatches(source: BufferedSource) {
            val batches =
                M3uParser
                    .parse(source)
                    .map(M3uClassifier::classify)
                    .chunked(CATALOG_BATCH_SIZE)
                    .iterator()
            while (true) {
                val batch = readingErrors { if (batches.hasNext()) batches.next() else null } ?: break
                emit(batch)
            }
        }
    }
