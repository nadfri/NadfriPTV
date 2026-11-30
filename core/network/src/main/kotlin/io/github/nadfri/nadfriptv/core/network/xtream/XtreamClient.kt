package io.github.nadfri.nadfriptv.core.network.xtream

import dagger.Lazy
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.model.AccountInfo
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.MovieDetails
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.CatalogException
import io.github.nadfri.nadfriptv.core.network.RemoteCategory
import io.github.nadfri.nadfriptv.core.network.RemoteChannel
import io.github.nadfri.nadfriptv.core.network.RemoteEpisode
import io.github.nadfri.nadfriptv.core.network.RemoteMovie
import io.github.nadfri.nadfriptv.core.network.RemoteSeries
import io.github.nadfri.nadfriptv.core.network.http.open
import io.github.nadfri.nadfriptv.core.network.http.readingErrors
import io.github.nadfri.nadfriptv.core.network.http.skipByteOrderMark
import io.github.nadfri.nadfriptv.core.network.http.startsWithJsonArray
import io.github.nadfri.nadfriptv.core.network.http.unzippedStream
import io.github.nadfri.nadfriptv.core.network.xmltv.XmltvParser
import io.github.nadfri.nadfriptv.core.network.xmltv.readingGuide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.DecodeSequenceMode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.decodeToSequence
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import javax.inject.Inject

/** Items per emitted list: the database writes one transaction per list. */
const val CATALOG_BATCH_SIZE = 500

/**
 * Client of the Xtream Codes `player_api.php`. Big lists (channels, movies, series) are decoded as a
 * stream and emitted in batches of [CATALOG_BATCH_SIZE]: a 50 000-entry catalogue is never held in memory.
 */
@OptIn(ExperimentalSerializationApi::class)
class XtreamClient
    @Inject
    constructor(
        // Built on first use, on the IO dispatcher: creating it sets up TLS (close to a second on an
        // old TV), which must never happen on the main thread while a screen opens.
        private val http: Lazy<OkHttpClient>,
        private val dispatchers: AppDispatchers,
    ) {
        /**
         * Checks the credentials. Throws [CatalogException.InvalidCredentials] or
         * [CatalogException.AccountExpired].
         */
        suspend fun authenticate(connection: PlaylistConnection.Xtream): AccountInfo {
            val user =
                fetchUserInfo(connection)?.takeIf { it.auth == "1" } ?: throw CatalogException.InvalidCredentials()
            val info = user.toAccountInfo()
            if (user.status.equals("expired", ignoreCase = true)) throw CatalogException.AccountExpired(info.expiresAt)
            return info
        }

        /** Some panels refuse wrong credentials with HTTP 401 / 403 instead of `"auth": 0`. */
        private suspend fun fetchUserInfo(connection: PlaylistConnection.Xtream): XtreamUserInfoDto? =
            try {
                getObject(XtreamUrls.api(connection), XtreamAuthDto.serializer()).user
            } catch (e: CatalogException.HttpError) {
                if (e.code in AUTH_REFUSED_CODES) null else throw e
            }

        suspend fun categories(connection: PlaylistConnection.Xtream, type: ContentType): List<RemoteCategory> {
            val action =
                when (type) {
                    ContentType.LIVE -> "get_live_categories"
                    ContentType.MOVIE -> "get_vod_categories"
                    ContentType.SERIES -> "get_series_categories"
                }
            val batches = mutableListOf<RemoteCategory>()
            streamList(XtreamUrls.api(connection, action), XtreamCategoryDto.serializer()) { it.toRemote() }
                .collect { batches += it }
            return batches
        }

        fun liveStreams(connection: PlaylistConnection.Xtream): Flow<List<RemoteChannel>> =
            streamList(XtreamUrls.api(connection, "get_live_streams"), XtreamLiveDto.serializer()) { it.toRemote() }

        fun movies(connection: PlaylistConnection.Xtream): Flow<List<RemoteMovie>> =
            streamList(XtreamUrls.api(connection, "get_vod_streams"), XtreamVodDto.serializer()) { it.toRemote() }

        fun series(connection: PlaylistConnection.Xtream): Flow<List<RemoteSeries>> =
            streamList(XtreamUrls.api(connection, "get_series"), XtreamSeriesDto.serializer()) { it.toRemote() }

        /** Detail sheet of a movie, or null when the panel has none. */
        suspend fun movieDetails(connection: PlaylistConnection.Xtream, movieId: String): MovieDetails? {
            val url = XtreamUrls.api(connection, "get_vod_info", "vod_id" to movieId)
            val info = getObject(url, XtreamVodInfoDto.serializer()).info as? JsonObject ?: return null
            return readingErrors { XtreamJson.decodeFromJsonElement<XtreamVodInfoBodyDto>(info) }.toDetails()
        }

        suspend fun seriesEpisodes(connection: PlaylistConnection.Xtream, seriesId: String): List<RemoteEpisode> {
            val url = XtreamUrls.api(connection, "get_series_info", "series_id" to seriesId)
            val episodes = getObject(url, XtreamSeriesInfoDto.serializer()).episodes
            return readingErrors {
                episodeObjects(episodes).mapNotNull { (season, element) ->
                    val dto = XtreamJson.decodeFromJsonElement<XtreamEpisodeDto>(element)
                    val info =
                        (dto.info as? JsonObject)?.let {
                            XtreamJson.decodeFromJsonElement<XtreamEpisodeInfoDto>(
                                it,
                            )
                        }
                    dto.toRemote(season, info)
                }
            }
        }

        /** The next programmes of one channel (small answer, used before the full guide is loaded). */
        suspend fun shortEpg(connection: PlaylistConnection.Xtream, streamId: String, limit: Int): List<EpgProgram> {
            val url = XtreamUrls.api(connection, "get_short_epg", "stream_id" to streamId, "limit" to limit.toString())
            return getObject(url, XtreamShortEpgDto.serializer()).listings.mapNotNull { it.toProgram(streamId) }
        }

        private suspend fun <T> getObject(url: HttpUrl, deserializer: DeserializationStrategy<T>): T =
            withContext(dispatchers.io) {
                http.get().open(url).use { response ->
                    readingErrors {
                        val source = response.body.source()
                        source.skipByteOrderMark()
                        XtreamJson.decodeFromStream(deserializer, source.inputStream())
                    }
                }
            }

        /**
         * The TV guide (`xmltv.php`), in batches. Only the programmes [keep] accepts are built: the
         * full guide of a big provider covers thousands of channels the playlist may not even have.
         */
        fun guide(
            connection: PlaylistConnection.Xtream,
            keep: (epgChannelId: String, startAt: Long, endAt: Long) -> Boolean,
        ): Flow<List<EpgProgram>> =
            flow {
                http.get().open(XtreamUrls.xmltv(connection)).use { response ->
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

        private fun <D, R : Any> streamList(
            url: HttpUrl,
            deserializer: DeserializationStrategy<D>,
            map: (D) -> R?,
        ): Flow<List<R>> =
            flow {
                http.get().open(url).use { response ->
                    val source = response.body.source()
                    // An empty catalogue sometimes comes back as `{}` or `null` instead of `[]`.
                    val isArray =
                        readingErrors {
                            source.skipByteOrderMark()
                            source.startsWithJsonArray()
                        }
                    if (!isArray) return@use
                    val batches =
                        XtreamJson
                            .decodeToSequence(source.inputStream(), deserializer, DecodeSequenceMode.ARRAY_WRAPPED)
                            .mapNotNull(map)
                            .chunked(CATALOG_BATCH_SIZE)
                            .iterator()
                    while (true) {
                        val batch = readingErrors { if (batches.hasNext()) batches.next() else null } ?: break
                        emit(batch)
                    }
                }
            }.flowOn(dispatchers.io)

        private companion object {
            val AUTH_REFUSED_CODES = setOf(401, 403)
        }
    }
