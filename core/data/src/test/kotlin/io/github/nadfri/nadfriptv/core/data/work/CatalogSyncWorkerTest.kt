package io.github.nadfri.nadfriptv.core.data.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.DataFixture
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.testing.TestResources
import io.github.nadfri.nadfriptv.core.testing.testDispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Plan step 5: the sync runs in a WorkManager worker. */
@RunWith(RobolectricTestRunner::class)
class CatalogSyncWorkerTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var fixture: DataFixture? = null
    private val guideRequests = mutableListOf<Long>()
    private val automaticStarts = mutableListOf<Pair<Long, Boolean>>()

    @After
    fun tearDown() {
        fixture?.close()
    }

    private fun TestScope.data() =
        DataFixture(backgroundScope, folder.root, testDispatchers(testScheduler)).also { fixture = it }

    private fun worker(
        data: DataFixture,
        playlistId: Long,
        background: Boolean,
        attempt: Int = 0,
        input: Data = SyncWorkData.input(playlistId, background),
    ) = TestListenableWorkerBuilder<CatalogSyncWorker>(ApplicationProvider.getApplicationContext())
        .setInputData(input)
        .setRunAttemptCount(attempt)
        .setWorkerFactory(
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker =
                    CatalogSyncWorker(
                        appContext,
                        workerParameters,
                        data.syncer,
                        guide = { guideRequests += it },
                        automatic = { id, needsNetwork -> automaticStarts += id to needsNetwork },
                    )
            },
        ).build()

    @Test
    fun `a successful sync returns the final counts`() =
        runTest {
            val data = data()
            data.answerXtream(live = 30)
            val id = data.playlists.add("Salon", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))

            val result = worker(data, id, background = false).doWork()

            assertThat(result).isInstanceOf(ListenableWorker.Result.Success::class.java)
            val progress = SyncWorkData.readProgress(result.outputData)
            assertThat((progress.live as TypeProgress.Done).items).isEqualTo(30)
            assertThat(guideRequests).containsExactly(id)
        }

    @Test
    fun `a sync started by the user fails at once with the reason`() =
        runTest {
            val data = data()
            data.answer("/player_api.php", TestResources.text("xtream/auth_expired.json"))
            val id = data.playlists.add("Salon", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))

            val result = worker(data, id, background = false).doWork()

            assertThat(result).isInstanceOf(ListenableWorker.Result.Failure::class.java)
            assertThat(SyncWorkData.readError(result.outputData)).isEqualTo(SyncError.ACCOUNT_EXPIRED)
            assertThat(guideRequests).isEmpty()
        }

    @Test
    fun `a scheduled sync retries network failures a few times, never wrong credentials`() =
        runTest {
            val data = data()
            val id = data.playlists.add("Salon", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))
            data.server.close()

            assertThat(worker(data, id, background = true).doWork()).isEqualTo(ListenableWorker.Result.retry())
            assertThat(worker(data, id, background = true, attempt = 3).doWork())
                .isInstanceOf(ListenableWorker.Result.Failure::class.java)
            assertThat(worker(data, 999, background = true).doWork())
                .isInstanceOf(ListenableWorker.Result.Failure::class.java)
        }

    @Test
    fun `the scheduled work only starts the one-time sync that the screens watch`() =
        runTest {
            val data = data()
            val id = data.playlists.add("Salon", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))

            val result =
                worker(data, id, background = true, input = SyncWorkData.trigger(id, needsNetwork = true)).doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(automaticStarts).containsExactly(id to true)
            assertThat(guideRequests).isEmpty()
        }
}
