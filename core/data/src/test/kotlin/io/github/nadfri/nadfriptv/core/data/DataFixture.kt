package io.github.nadfri.nadfriptv.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.CatalogRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlaybackRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistRepository
import io.github.nadfri.nadfriptv.core.data.sync.CatalogSyncer
import io.github.nadfri.nadfriptv.core.data.sync.CatalogTables
import io.github.nadfri.nadfriptv.core.data.sync.M3uCatalogSync
import io.github.nadfri.nadfriptv.core.data.sync.PlaylistFileOpener
import io.github.nadfri.nadfriptv.core.data.sync.XtreamCatalogSync
import io.github.nadfri.nadfriptv.core.database.CatalogDatabase
import io.github.nadfri.nadfriptv.core.database.RoomTransactionRunner
import io.github.nadfri.nadfriptv.core.datastore.AesGcmCipher
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.network.m3u.M3uClient
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import kotlinx.coroutines.CoroutineScope
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.KeyGenerator

/**
 * The real data layer (in-memory Room, encrypted DataStore, OkHttp) against a fake Xtream / M3U
 * server whose answers each test sets in [responses], keyed by `action` (or by path for M3U).
 */
class DataFixture(scope: CoroutineScope, folder: File, dispatchers: AppDispatchers) : AutoCloseable {
    val server = MockWebServer().apply { start() }
    val responses = ConcurrentHashMap<String, MockResponse>()
    var now = 1_000L
    var fileContent = ""

    val database = CatalogDatabase.create(ApplicationProvider.getApplicationContext(), name = null)
    private val key = KeyGenerator.getInstance("AES").apply { init(KEY_BITS) }.generateKey()
    val credentials =
        CredentialStore(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder, "credentials.preferences_pb") },
            AesGcmCipher { key },
            dispatchers,
        )
    private val http = OkHttpClient()
    private val clock = Clock { now }
    private val xtreamClient = XtreamClient(http, dispatchers)
    private val tables =
        CatalogTables(
            database.categoryDao(),
            database.channelDao(),
            database.movieDao(),
            database.seriesDao(),
            database.episodeDao(),
            RoomTransactionRunner(database),
        )

    val syncer =
        CatalogSyncer(
            credentials,
            database.playlistDao(),
            database.seriesDao(),
            XtreamCatalogSync(xtreamClient, tables),
            M3uCatalogSync(tables),
            M3uClient(http, dispatchers),
            PlaylistFileOpener { fileContent.byteInputStream() },
            clock,
        )
    val playlists = PlaylistRepository(database.playlistDao(), credentials, clock)
    val catalog =
        CatalogRepository(
            database.categoryDao(),
            database.channelDao(),
            database.movieDao(),
            database.seriesDao(),
            database.episodeDao(),
        )
    val playback = PlaybackRepository(credentials, database.playbackPositionDao(), xtreamClient)

    val serverUrl: String get() = server.url("/").toString()

    init {
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val key = request.url.queryParameter("action") ?: request.url.encodedPath
                    return responses[key] ?: MockResponse.Builder().code(NOT_FOUND).build()
                }
            }
    }

    fun answer(key: String, body: String, code: Int = 200) {
        responses[key] =
            MockResponse
                .Builder()
                .code(code)
                .body(body)
                .build()
    }

    override fun close() {
        server.close()
        database.close()
    }

    private companion object {
        const val KEY_BITS = 256
        const val NOT_FOUND = 404
    }
}
