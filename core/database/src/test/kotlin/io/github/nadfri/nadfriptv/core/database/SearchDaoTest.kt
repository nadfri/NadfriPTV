package io.github.nadfri.nadfriptv.core.database

import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.sortName
import io.github.nadfri.nadfriptv.core.database.entity.MovieEntity
import io.github.nadfri.nadfriptv.core.database.entity.PlaylistEntity
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.testing.CatalogGenerator
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.measureTimedValue

@RunWith(RobolectricTestRunner::class)
class SearchDaoTest {
    private lateinit var database: CatalogDatabase
    private var playlistId = 0L

    @Before
    fun setUp() =
        runTest {
            database = CatalogDatabase.create(ApplicationProvider.getApplicationContext(), name = null)
            playlistId =
                database.playlistDao().insert(
                    PlaylistEntity(name = "Maison", kind = PlaylistKind.XTREAM, createdAt = 1),
                )
        }

    @After
    fun tearDown() = database.close()

    private fun movie(remoteId: String, name: String, rating: Float? = null) =
        MovieEntity(
            playlistId = playlistId,
            remoteId = remoteId,
            name = name,
            categoryRemoteId = "c",
            posterUrl = null,
            rating = rating,
            year = null,
            addedAt = null,
            streamUrl = null,
            containerExtension = null,
            contentHash = 0,
            sortName = name.sortName(),
        )

    private suspend fun movies(names: List<String>) {
        val dao = database.movieDao()
        dao.insertAll(names.mapIndexed { index, name -> movie("$index", name, rating = index.toFloat()) })
        dao.rebuildSearch(playlistId)
    }

    private suspend fun search(text: String, limit: Int = 100) =
        database.searchDao().movies(
            playlistId,
            FtsQuery.from(text)!!,
            start = "${text.sortName()}%",
            wordStart = "% ${text.sortName()}%",
            limit = limit,
        )

    @Test
    fun `the best matches come first, so the limit leaves out the others`() =
        runTest {
            movies(listOf("Le retour d'Avatar", "Avatar", "Mon voyage", "Avatarium"))

            assertThat(
                search("avat").map { it.name },
            ).containsExactly("Avatarium", "Avatar", "Le retour d'Avatar").inOrder()
            assertThat(search("avat", limit = 2).map { it.name }).containsExactly("Avatarium", "Avatar")
        }

    @Test
    fun `accents and case are ignored`() =
        runTest {
            movies(listOf("Été Indien", "Hiver"))

            assertThat(search("ETE").map { it.name }).containsExactly("Été Indien")
        }

    @Test
    fun `a search in 50 000 titles takes less than 50 ms`() =
        runTest {
            val dao = database.movieDao()
            (0 until 50_000).chunked(5_000).forEach { ids ->
                dao.insertAll(ids.map { movie("$it", CatalogGenerator.title(it), rating = (it % 10).toFloat()) })
            }
            dao.rebuildSearch(playlistId)
            search("warm up")

            // The best of a few runs: a shared machine pauses now and then, the search itself does not.
            val timings =
                listOf("ete", "royaume ombre", "lumi").associateWith { text ->
                    (1..RUNS).minOf {
                        val (rows, took) = measureTimedValue { search(text, limit = 2_000) }
                        assertThat(rows).isNotEmpty()
                        took.inWholeMilliseconds
                    }
                }

            println("Search in 50 000 titles (ms): $timings")
            // The 50 ms budget is checked on a developer's machine (≈ 10 ms there); CI machines are slower
            // and vary, so there the bound only catches a search gone badly wrong (as in LargeImportTest).
            val budget = if (System.getenv("CI") == null) BUDGET_MS else CI_BUDGET_MS
            assertThat(timings.values.max()).isLessThan(budget)
        }

    private companion object {
        const val RUNS = 5
        const val BUDGET_MS = 50L
        const val CI_BUDGET_MS = 250L
    }
}
