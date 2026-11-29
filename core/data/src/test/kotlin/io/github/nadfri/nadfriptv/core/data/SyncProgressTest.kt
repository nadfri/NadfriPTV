package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.data.sync.TypeProgress
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.testing.CatalogGenerator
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

/** Plan step 5: progress per content type, channels first. */
@RunWith(RobolectricTestRunner::class)
class SyncProgressTest {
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
    fun `Xtream - channels are complete before movies start, then series`() =
        runTest {
            val data = data()
            data.answerXtream(live = 1_200, movies = 700, series = 10)
            val id = data.playlists.add("Salon", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))
            val snapshots = mutableListOf<SyncProgress>()

            data.syncer.sync(id) { snapshots += it }

            val firstMovieUpdate = snapshots.indexOfFirst { it.movies != TypeProgress.Waiting }
            assertThat(snapshots[firstMovieUpdate].live).isInstanceOf(TypeProgress.Done::class.java)
            assertThat(snapshots[firstMovieUpdate].series).isEqualTo(TypeProgress.Waiting)
            assertThat(snapshots).contains(SyncProgress(live = TypeProgress.Running(500)))
            val liveCategories =
                data.catalog
                    .categories(id, ContentType.LIVE)
                    .first()
                    .size
            assertThat(snapshots.last().live).isEqualTo(TypeProgress.Done(1_200, liveCategories))
            val movieCategories =
                data.catalog
                    .categories(id, ContentType.MOVIE)
                    .first()
                    .size
            assertThat(snapshots.last().movies).isEqualTo(TypeProgress.Done(700, movieCategories))
            assertThat((snapshots.last().series as TypeProgress.Done).items).isEqualTo(10)
        }

    @Test
    fun `M3U - the three types progress together and end with their group counts`() =
        runTest {
            val data = data()
            data.answer("/list.m3u", TestResources.text("m3u/small.m3u"))
            val id = data.playlists.add("M3U", PlaylistConnection.M3uUrl("${data.serverUrl}list.m3u"))
            val snapshots = mutableListOf<SyncProgress>()

            data.syncer.sync(id) { snapshots += it }

            assertThat(snapshots.first()).isEqualTo(
                SyncProgress(TypeProgress.Running(0), TypeProgress.Running(0), TypeProgress.Running(0)),
            )
            assertThat(snapshots.last().live).isEqualTo(TypeProgress.Done(4, 3))
            assertThat(snapshots.last().movies).isEqualTo(TypeProgress.Done(1, 1))
            assertThat(snapshots.last().series).isEqualTo(TypeProgress.Done(1, 1))
        }

    @Test
    fun `a large M3U reports intermediate counts`() =
        runTest {
            val data = data()
            data.answer("/big.m3u", CatalogGenerator.m3u(2_000))
            val id = data.playlists.add("M3U", PlaylistConnection.M3uUrl("${data.serverUrl}big.m3u"))
            val snapshots = mutableListOf<SyncProgress>()

            data.syncer.sync(id) { snapshots += it }

            assertThat(snapshots.size).isAtLeast(4)
            assertThat(snapshots.map { it.live }.filterIsInstance<TypeProgress.Running>().map { it.items })
                .isInOrder()
        }
}
