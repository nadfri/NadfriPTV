package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.repository.ConnectResult
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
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

/** Plan step 5: wrong details are reported on the Connexion screen, and nothing is saved. */
@RunWith(RobolectricTestRunner::class)
class PlaylistConnectorTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var fixture: DataFixture? = null

    @After
    fun tearDown() {
        fixture?.close()
    }

    private fun TestScope.data() =
        DataFixture(backgroundScope, folder.root, testDispatchers(testScheduler)).also { fixture = it }

    @Test
    fun `valid Xtream details are saved, made active and synced`() =
        runTest {
            val data = data()
            data.answerXtream()

            val result = data.connector.connect("Salon", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))

            val id = (result as ConnectResult.Connected).playlistId
            assertThat(data.playlists.get(id)?.name).isEqualTo("Salon")
            assertThat(
                data.preferences.preferences
                    .first()
                    .activePlaylistId,
            ).isEqualTo(id)
            assertThat(data.syncRequests.map { it.id }).containsExactly(id)
        }

    @Test
    fun `wrong credentials are reported and nothing is saved`() =
        runTest {
            val data = data()
            data.answer("/player_api.php", TestResources.text("xtream/auth_refused.json"))

            val result = data.connector.connect("Salon", PlaylistConnection.Xtream(data.serverUrl, "demo", "wrong"))

            assertThat(result).isEqualTo(ConnectResult.Failed(SyncError.INVALID_CREDENTIALS))
            assertThat(data.playlists.all.first()).isEmpty()
            assertThat(data.syncRequests).isEmpty()
        }

    @Test
    fun `an M3U link that is not a playlist, or that refuses access`() =
        runTest {
            val data = data()
            data.answer("/page.html", "<html><body>Bienvenue</body></html>")
            data.answer("/denied.m3u", "", code = 403)

            assertThat(data.connector.connect("A", PlaylistConnection.M3uUrl("${data.serverUrl}page.html")))
                .isEqualTo(ConnectResult.Failed(SyncError.NOT_A_PLAYLIST))
            assertThat(data.connector.connect("B", PlaylistConnection.M3uUrl("${data.serverUrl}denied.m3u")))
                .isEqualTo(ConnectResult.Failed(SyncError.INVALID_CREDENTIALS))
            assertThat(data.connector.connect("C", PlaylistConnection.M3uUrl("pas une adresse")))
                .isEqualTo(ConnectResult.Failed(SyncError.INVALID_ADDRESS))
        }

    @Test
    fun `an unreachable server`() =
        runTest {
            val data = data()
            val url = data.serverUrl
            data.server.close()

            assertThat(data.connector.connect("A", PlaylistConnection.Xtream(url, "demo", "secret")))
                .isEqualTo(ConnectResult.Failed(SyncError.SERVER_UNREACHABLE))
        }

    @Test
    fun `a local file is read, and an unreadable one is reported`() =
        runTest {
            val data = data()
            data.fileContent = TestResources.text("m3u/small.m3u")

            assertThat(data.connector.connect("Fichier", PlaylistConnection.M3uFile("content://file")))
                .isInstanceOf(ConnectResult.Connected::class.java)

            data.fileReadable = false
            assertThat(data.connector.connect("Fichier", PlaylistConnection.M3uFile("content://gone")))
                .isEqualTo(ConnectResult.Failed(SyncError.FILE_UNREADABLE))
        }
}
