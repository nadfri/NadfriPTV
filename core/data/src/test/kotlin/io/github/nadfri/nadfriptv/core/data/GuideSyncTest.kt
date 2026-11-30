package io.github.nadfri.nadfriptv.core.data

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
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

/** SPEC-UX § 7: the TV guide is updated on its own, and only what the screens need is kept. */
@RunWith(RobolectricTestRunner::class)
class GuideSyncTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var fixture: DataFixture? = null

    @After
    fun tearDown() {
        fixture?.close()
    }

    private suspend fun TestScope.setUp(): Pair<DataFixture, Long> {
        val data = DataFixture(backgroundScope, folder.root, testDispatchers(testScheduler)).also { fixture = it }
        data.now = NOW
        data.answerXtream(live = 2)
        val id = data.playlists.add("Maison", PlaylistConnection.Xtream(data.serverUrl, "demo", "secret"))
        data.syncer.sync(id)
        return data to id
    }

    private fun programme(channel: String, startHour: String, stopHour: String, title: String) =
        """<programme start="20261130${startHour}0000 +0000" stop="20261130${stopHour}0000 +0000" channel="$channel">
        <title>$title</title></programme>"""

    private fun guide(vararg programmes: String) = """<?xml version="1.0"?><tv>${programmes.joinToString("")}</tv>"""

    @Test
    fun `only the playlist's channels and the shown window are kept`() =
        runTest {
            val (data, id) = setUp()
            data.answer(
                "/xmltv.php",
                guide(
                    programme("ch0.fr", "17", "18", "Journal"),
                    programme("ch1.fr", "18", "19", "Film"),
                    programme("other.uk", "17", "18", "Elsewhere"),
                    programme("ch0.fr", "05", "06", "Too old"),
                ),
            )

            val kept = data.guide.sync(id)

            assertThat(kept).isEqualTo(2)
            val shown =
                data.database
                    .epgDao()
                    .observeBetween(id, listOf("ch0.fr", "ch1.fr"), NOW, NOW + DAY)
                    .first()
            assertThat(shown.map { it.title }).containsExactly("Journal", "Film").inOrder()
        }

    @Test
    fun `a new guide replaces the old one, and a failed download keeps it`() =
        runTest {
            val (data, id) = setUp()
            data.answer("/xmltv.php", guide(programme("ch0.fr", "17", "18", "Journal")))
            data.guide.sync(id)
            data.answer("/xmltv.php", guide(programme("ch0.fr", "17", "18", "Édition spéciale")))
            data.guide.sync(id)
            data.answer("/xmltv.php", "", code = 500)

            runCatching { data.guide.sync(id) }

            val titles =
                data.database
                    .epgDao()
                    .observeBetween(id, listOf("ch0.fr"), NOW, NOW + DAY)
                    .first()
                    .map { it.title }
            assertThat(titles).containsExactly("Édition spéciale")
        }

    private companion object {
        /** 2026-11-30 17:30 UTC. */
        const val NOW = 1_796_059_800_000L
        const val DAY = 24 * 60 * 60 * 1000L
    }
}
