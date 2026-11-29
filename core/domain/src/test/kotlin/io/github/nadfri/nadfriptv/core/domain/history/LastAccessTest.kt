package io.github.nadfri.nadfriptv.core.domain.history

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import org.junit.Test

/** SPEC-UX § 3: Home sorted by last access, history in My list. */
class LastAccessTest {
    private fun position(id: Long, at: Long, positionMs: Long = 60_000, type: ContentType = ContentType.MOVIE) =
        PlaybackPosition(type, id, positionMs, durationMs = 100_000_000, updatedAt = at)

    @Test
    fun `spec 3 - most recently opened first, never opened keep their order after`() {
        val lastAccess = mapOf("b" to 10L, "d" to 30L)

        val sorted = LastAccess.sortedByLastAccess(listOf("a", "b", "c", "d", "e")) { lastAccess[it] }

        assertThat(sorted).containsExactly("d", "b", "a", "c", "e").inOrder()
    }

    @Test
    fun `history keeps one entry per content, latest first, limited`() {
        val positions =
            listOf(
                position(1, at = 10),
                position(2, at = 20),
                position(1, at = 30),
                position(1, at = 5, type = ContentType.SERIES),
            )

        val history = LastAccess.history(positions, limit = 2)

        assertThat(history.map { it.contentId to it.updatedAt }).containsExactly(1L to 30L, 2L to 20L).inOrder()
    }

    @Test
    fun `the resume row leaves out barely started and finished contents`() {
        val positions =
            listOf(
                position(1, at = 10, positionMs = 10_000),
                position(2, at = 20),
                position(3, at = 30, positionMs = 99_000_000),
                position(4, at = 40),
            )

        assertThat(LastAccess.continueWatching(positions, limit = 5).map { it.contentId })
            .containsExactly(4L, 2L)
            .inOrder()
    }
}
