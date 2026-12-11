package io.github.nadfri.nadfriptv.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.data.repository.BrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.CatalogRepository
import io.github.nadfri.nadfriptv.core.data.repository.CheckedPlaylistConnector
import io.github.nadfri.nadfriptv.core.data.repository.FavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.GuideRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.NewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlaybackRepository
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistConnector
import io.github.nadfri.nadfriptv.core.data.repository.PlaylistRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomBrowseRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomFavoritesRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomNewEpisodesRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomNewTitlesRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomPlaylistRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomSearchRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomTitleRepository
import io.github.nadfri.nadfriptv.core.data.repository.RoomVodRepository
import io.github.nadfri.nadfriptv.core.data.repository.SearchRepository
import io.github.nadfri.nadfriptv.core.data.repository.SeeAllCounter
import io.github.nadfri.nadfriptv.core.data.repository.TitleRepository
import io.github.nadfri.nadfriptv.core.data.repository.VodRepository
import io.github.nadfri.nadfriptv.core.data.repository.WatchHistoryRepository
import io.github.nadfri.nadfriptv.core.data.sync.CatalogSyncer
import io.github.nadfri.nadfriptv.core.data.sync.CatalogTables
import io.github.nadfri.nadfriptv.core.data.sync.GuideSyncer
import io.github.nadfri.nadfriptv.core.data.sync.M3uCatalogSync
import io.github.nadfri.nadfriptv.core.data.sync.NewEpisodesTracker
import io.github.nadfri.nadfriptv.core.data.sync.PlaylistFileOpener
import io.github.nadfri.nadfriptv.core.data.sync.XtreamCatalogSync
import io.github.nadfri.nadfriptv.core.data.work.CatalogSyncController
import io.github.nadfri.nadfriptv.core.data.work.SyncStatus
import io.github.nadfri.nadfriptv.core.database.CatalogDatabase
import io.github.nadfri.nadfriptv.core.database.RoomTransactionRunner
import io.github.nadfri.nadfriptv.core.datastore.AesGcmCipher
import io.github.nadfri.nadfriptv.core.datastore.CategorySettingsDataSource
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.datastore.UserPreferencesDataSource
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.network.m3u.M3uClient
import io.github.nadfri.nadfriptv.core.network.xmltv.XmltvClient
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import io.github.nadfri.nadfriptv.core.testing.CatalogGenerator
import io.github.nadfri.nadfriptv.core.testing.TestResources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.emptyFlow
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
    var fileReadable = true

    private val fileOpener =
        PlaylistFileOpener {
            if (!fileReadable) throw java.io.FileNotFoundException("gone")
            fileContent.byteInputStream()
        }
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
    private val xtreamClient = XtreamClient({ http }, dispatchers)
    private val tables =
        CatalogTables(
            database.categoryDao(),
            database.channelDao(),
            database.movieDao(),
            database.seriesDao(),
            database.episodeDao(),
            RoomTransactionRunner(database),
            database.playlistDao(),
            database.newTitleDao(),
            clock,
        )

    val preferences =
        UserPreferencesDataSource(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder, "prefs.preferences_pb") },
        )
    val newEpisodes: NewEpisodesRepository =
        RoomNewEpisodesRepository(database.newEpisodesDao(), database.seriesDao(), preferences, clock)
    val syncer =
        CatalogSyncer(
            credentials,
            database.playlistDao(),
            database.seriesDao(),
            XtreamCatalogSync(xtreamClient, tables),
            M3uCatalogSync(tables),
            M3uClient({ http }, dispatchers),
            fileOpener,
            clock,
            NewEpisodesTracker(database.episodeDao(), database.newEpisodesDao(), clock),
            preferences,
            database.newTitleDao(),
        )
    val newTitles: NewTitlesRepository = RoomNewTitlesRepository(database.newTitleDao(), clock)
    val guide =
        GuideSyncer(
            credentials,
            database.channelDao(),
            database.epgDao(),
            XmltvClient({ http }, dispatchers),
            RoomTransactionRunner(database),
            clock,
        )
    val playlists: PlaylistRepository = RoomPlaylistRepository(database.playlistDao(), credentials, clock)
    val catalog =
        CatalogRepository(
            database.categoryDao(),
            database.channelDao(),
            database.movieDao(),
            database.seriesDao(),
            database.episodeDao(),
        )
    val history =
        WatchHistoryRepository(
            database.playbackPositionDao(),
            database.movieDao(),
            database.seriesDao(),
            database.episodeDao(),
            database.channelDao(),
        )
    val search: SearchRepository =
        RoomSearchRepository(database.searchDao(), database.categoryDao(), database.favoriteDao(), history, preferences)

    /** The channels the search finds for [text]. */
    suspend fun searchChannels(playlistId: Long, text: String): List<String> =
        search.search(playlistId, text, limit = 5).filter { it.kind == SearchKind.CHANNEL }.map { it.name }

    val playback = PlaybackRepository(credentials, database.playbackPositionDao(), xtreamClient)
    private val categorySettings =
        CategorySettingsDataSource(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder, "categories.preferences_pb") },
        )
    val browse: BrowseRepository =
        RoomBrowseRepository(
            preferences,
            categorySettings,
            playlists,
            catalog,
            SeeAllCounter(database.movieDao(), database.seriesDao()),
            history,
            GuideRepository(database.epgDao()),
        )
    val vod: VodRepository =
        RoomVodRepository(
            catalog,
            categorySettings,
            preferences,
            database.movieDao(),
            database.seriesDao(),
            database.playbackPositionDao(),
        )
    val titles: TitleRepository =
        RoomTitleRepository(
            database.movieDao(),
            database.seriesDao(),
            database.episodeDao(),
            database.playbackPositionDao(),
            playback,
            syncer,
        )
    val favorites: FavoritesRepository = RoomFavoritesRepository(database.favoriteDao(), history, clock)
    val syncRequests = mutableListOf<Playlist>()
    private val recordingSync =
        object : CatalogSyncController {
            override fun syncNow(playlist: Playlist, only: ContentType?) {
                syncRequests += playlist
            }

            override fun status(playlistId: Long) = emptyFlow<SyncStatus>()
        }
    val connector: PlaylistConnector =
        CheckedPlaylistConnector(
            xtreamClient,
            M3uClient({ http }, dispatchers),
            fileOpener,
            playlists,
            preferences,
            recordingSync,
        )

    /** A complete Xtream server: login, categories and [live] / [movies] / [series] entries. */
    fun answerXtream(live: Int = 30, movies: Int = 20, series: Int = 10) {
        answer("/player_api.php", TestResources.text("xtream/auth_ok.json"))
        answer("get_live_categories", CatalogGenerator.xtreamCategories("Live"))
        answer("get_vod_categories", CatalogGenerator.xtreamCategories("Films"))
        answer("get_series_categories", CatalogGenerator.xtreamCategories("Séries"))
        answer("get_live_streams", CatalogGenerator.xtreamLiveStreams(live))
        answer("get_vod_streams", CatalogGenerator.xtreamMovies(movies))
        answer("get_series", CatalogGenerator.xtreamSeries(series))
    }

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
