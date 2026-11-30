package io.github.nadfri.nadfriptv.core.domain.episodes

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Episode
import io.github.nadfri.nadfriptv.core.model.PlaybackPosition
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import org.junit.Test

class SeriesResumeTest {
    private val episodes =
        listOf(episode(21, 2, 1), episode(11, 1, 1), episode(12, 1, 2), episode(22, 2, 2))

    private fun episode(id: Long, season: Int, number: Int) =
        Episode(
            id,
            7,
            season,
            number,
            "S${season}E$number",
            3_000,
            null,
            StreamLocator.Direct("http://example.test/$id"),
        )

    private fun position(id: Long, at: Long, updatedAt: Long) =
        PlaybackPosition(ContentType.SERIES, id, positionMs = at, durationMs = 3_000_000, updatedAt = updatedAt)

    @Test
    fun `nothing watched starts with the first episode of the first season`() {
        val resume = SeriesProgress.resume(episodes, emptyList())

        assertThat(resume).isEqualTo(SeriesResume(episodes[1], null, started = false))
    }

    @Test
    fun `the episode played last is resumed where it stopped`() {
        val resume = SeriesProgress.resume(episodes, listOf(position(11, 2_990_000, 1), position(12, 600_000, 2)))

        assertThat(resume?.episode?.id).isEqualTo(12)
        assertThat(resume?.resumeAtMs).isEqualTo(600_000)
    }

    @Test
    fun `a watched episode leads to the next one, across seasons`() {
        val resume = SeriesProgress.resume(episodes, listOf(position(12, 2_990_000, 5)))

        assertThat(resume?.episode?.id).isEqualTo(21)
        assertThat(resume?.resumeAtMs).isNull()
        assertThat(resume?.started).isTrue()
    }

    @Test
    fun `positions of other content are ignored, no episode gives nothing`() {
        assertThat(SeriesProgress.resume(episodes, listOf(position(99, 600_000, 9)))?.episode?.id).isEqualTo(11)
        assertThat(SeriesProgress.resume(emptyList(), emptyList())).isNull()
    }
}
