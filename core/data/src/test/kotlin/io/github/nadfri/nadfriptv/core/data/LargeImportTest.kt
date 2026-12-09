package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.AppDispatchers
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.testing.CatalogGenerator
import io.github.nadfri.nadfriptv.core.testing.TestResources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.concurrent.thread

/**
 * Imports a 50 000-entry Xtream catalogue (30 000 channels, 15 000 movies, 5 000 series) through
 * the real stack, then syncs it again unchanged. Prints time and peak heap; results go in PLAN.md.
 * Real dispatchers: this measures actual work, not virtual time.
 */
@RunWith(RobolectricTestRunner::class)
class LargeImportTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var fixture: DataFixture? = null

    @After
    fun tearDown() {
        fixture?.close()
    }

    @Test
    fun `imports 50 000 entries in batches, then resyncs them without writing`() =
        runBlocking {
            val data =
                DataFixture(this, folder.root, AppDispatchers(Dispatchers.IO, Dispatchers.Default)).also {
                    fixture =
                        it
                }
            data.answer("/player_api.php", TestResources.text("xtream/auth_ok.json"))
            listOf("get_live_categories", "get_vod_categories", "get_series_categories").forEach {
                data.answer(it, CatalogGenerator.xtreamCategories(it))
            }
            data.answer("get_live_streams", CatalogGenerator.xtreamLiveStreams(30_000))
            data.answer("get_vod_streams", CatalogGenerator.xtreamMovies(15_000))
            data.answer("get_series", CatalogGenerator.xtreamSeries(5_000))
            val playlistId = data.playlists.add("Gros", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))

            val (first, firstPeak) = measurePeakHeap { data.syncer.sync(playlistId) }
            val (second, secondPeak) = measurePeakHeap { data.syncer.sync(playlistId) }

            println("LARGE_IMPORT first=${first.durationMs} ms peakHeap=${firstPeak / MB} MB")
            println("LARGE_IMPORT unchanged=${second.durationMs} ms peakHeap=${secondPeak / MB} MB")
            assertThat(first.channels.added + first.movies.added + first.series.added).isEqualTo(50_000)
            assertThat(second.channels.unchanged + second.movies.unchanged + second.series.unchanged).isEqualTo(50_000)
            assertThat(
                data.database
                    .searchDao()
                    .movies(playlistId, "film* 1234* 209*", "film%", "% film%", 5)
                    .map { it.name },
            ).contains("Film n°1234 (209)")
            // Loose bounds: CI machines vary; the real budget is checked on a TV box.
            assertThat(first.durationMs).isLessThan(120_000)
            assertThat(second.durationMs).isLessThan(first.durationMs)
        }

    /** Runs [block] while sampling the used heap every 10 ms; returns its result and the peak. */
    private suspend fun <T> measurePeakHeap(block: suspend () -> T): Pair<T, Long> {
        val runtime = Runtime.getRuntime()
        var peak = 0L
        var running = true
        val sampler =
            thread {
                while (running) {
                    peak = maxOf(peak, runtime.totalMemory() - runtime.freeMemory())
                    Thread.sleep(SAMPLE_MS)
                }
            }
        val result = block()
        running = false
        sampler.join()
        return result to peak
    }

    private companion object {
        const val MB = 1_048_576L
        const val SAMPLE_MS = 10L
    }
}
