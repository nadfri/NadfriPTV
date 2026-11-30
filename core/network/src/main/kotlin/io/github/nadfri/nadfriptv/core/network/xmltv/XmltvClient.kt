package io.github.nadfri.nadfriptv.core.network.xmltv

import dagger.Lazy
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.http.open
import io.github.nadfri.nadfriptv.core.network.http.unzippedStream
import io.github.nadfri.nadfriptv.core.network.xtream.CATALOG_BATCH_SIZE
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamUrls
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import javax.inject.Inject

/** What to keep of a guide: a programme of `epgChannelId` from `startAt` to `endAt`. */
typealias GuideFilter = (epgChannelId: String, startAt: Long, endAt: Long) -> Boolean

/**
 * Downloads an XMLTV guide (plain or gzip) and reads it as a stream, in batches. Only the programmes
 * the filter accepts are built: a big provider's guide covers thousands of channels the playlist
 * may not even have.
 */
class XmltvClient
    @Inject
    constructor(
        private val http: Lazy<OkHttpClient>,
        private val dispatchers: AppDispatchers,
    ) {
        /** The guide of an Xtream account (`xmltv.php`). */
        fun guide(connection: PlaylistConnection.Xtream, keep: GuideFilter): Flow<List<EpgProgram>> =
            guide(XtreamUrls.xmltv(connection), keep)

        private fun guide(url: HttpUrl, keep: GuideFilter): Flow<List<EpgProgram>> =
            flow {
                http.get().open(url).use { response ->
                    val batches =
                        readingGuide {
                            XmltvParser(keep)
                                .programs(response.body.source().unzippedStream())
                                .chunked(CATALOG_BATCH_SIZE)
                                .iterator()
                        }
                    while (true) {
                        val batch = readingGuide { if (batches.hasNext()) batches.next() else null } ?: break
                        emit(batch)
                    }
                }
            }.flowOn(dispatchers.io)
    }
