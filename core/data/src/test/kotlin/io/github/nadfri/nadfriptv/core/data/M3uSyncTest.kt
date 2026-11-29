package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncCounts
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import io.github.nadfri.nadfriptv.core.testing.TestResources
import io.github.nadfri.nadfriptv.core.testing.testDispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class M3uSyncTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var fixture: DataFixture? = null

    @After
    fun tearDown() {
        fixture?.close()
    }

    private fun TestScope.data() =
        DataFixture(backgroundScope, folder.root, testDispatchers(testScheduler)).also {
            fixture =
                it
        }

    @Test
    fun `imports channels, movies and series with their episodes`() =
        runTest {
            val data = data()
            data.answer("/list.m3u", TestResources.text("m3u/small.m3u"))
            val playlistId = data.playlists.add("M3U", PlaylistConnection.M3uUrl("${data.serverUrl}list.m3u"))

            val report = data.syncer.sync(playlistId)

            assertThat(report.channels).isEqualTo(SyncCounts(added = 4))
            assertThat(report.movies).isEqualTo(SyncCounts(added = 1))
            assertThat(report.series).isEqualTo(SyncCounts(added = 1))
            assertThat(report.episodes).isEqualTo(SyncCounts(added = 2))
            assertThat(
                data.catalog
                    .categories(playlistId, ContentType.LIVE)
                    .first()
                    .map { it.name },
            ).containsExactly("FR | Info, Actu", "Sport", "Radios")
                .inOrder()
            val series =
                data.catalog
                    .series(playlistId, "Series FR")
                    .first()
                    .single()
            assertThat(series.name).isEqualTo("La Serie")
            assertThat(
                data.catalog
                    .episodes(series.id)
                    .first()
                    .map { it.number },
            ).containsExactly(2, 3).inOrder()
            val channel =
                data.catalog
                    .channels(playlistId, "Sport")
                    .first()
                    .single()
            assertThat((channel.stream as StreamLocator.Direct).url).endsWith("/1002.ts")
        }

    @Test
    fun `reading the same file again changes nothing`() =
        runTest {
            val data = data()
            data.fileContent = TestResources.text("m3u/small.m3u")
            val playlistId = data.playlists.add("Fichier", PlaylistConnection.M3uFile("content://downloads/1"))
            data.syncer.sync(playlistId)

            val report = data.syncer.sync(playlistId)

            assertThat(report.channels).isEqualTo(SyncCounts(unchanged = 4))
            assertThat(report.episodes).isEqualTo(SyncCounts(unchanged = 2))
        }

    @Test
    fun `entries gone from the file are removed, with their episodes`() =
        runTest {
            val data = data()
            data.fileContent = TestResources.text("m3u/small.m3u")
            val playlistId = data.playlists.add("Fichier", PlaylistConnection.M3uFile("content://downloads/1"))
            data.syncer.sync(playlistId)
            // The same "Sport 1" entry as in small.m3u, everything else gone.
            data.fileContent = "#EXTM3U\n#EXTINF:-1 tvg-id=sport.fr tvg-chno=7 group-title='Sport',Sport 1\n" +
                "http://stream.example.test/live/user/pass/1002.ts\n"

            val report = data.syncer.sync(playlistId)

            assertThat(report.channels).isEqualTo(SyncCounts(removed = 3, unchanged = 1))
            assertThat(report.series.removed).isEqualTo(1)
            assertThat(data.catalog.categories(playlistId, ContentType.SERIES).first()).isEmpty()
            assertThat(data.catalog.search(playlistId, "info", 5).isEmpty).isTrue()
        }

    @Test
    fun `deleting a playlist forgets its connection details`() =
        runTest {
            val data = data()
            val playlistId = data.playlists.add("M3U", PlaylistConnection.M3uUrl("http://tv.example.test/list.m3u"))

            data.playlists.delete(playlistId)

            assertThat(data.credentials.get(playlistId)).isNull()
            assertThat(data.playlists.all.first()).isEmpty()
        }
}
