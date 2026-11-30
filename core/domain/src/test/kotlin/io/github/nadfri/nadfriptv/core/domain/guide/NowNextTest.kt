package io.github.nadfri.nadfriptv.core.domain.guide

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import org.junit.Test

class NowNextTest {
    private fun program(
        start: Long,
        end: Long,
        title: String,
        channel: String = "ch1",
    ) = EpgProgram(channel, start, end, title, null)

    @Test
    fun `the programme on air and the following one`() {
        val nowNext =
            NowNext.of(
                listOf(program(200, 300, "Film"), program(100, 200, "Journal"), program(300, 400, "Débat")),
                now = 150,
            )

        assertThat(nowNext.current?.title).isEqualTo("Journal")
        assertThat(nowNext.next?.title).isEqualTo("Film")
        assertThat(nowNext.progress(150)).isEqualTo(0.5f)
    }

    @Test
    fun `a gap in the guide gives no current programme but still the next one`() {
        val nowNext = NowNext.of(listOf(program(100, 200, "Journal"), program(300, 400, "Débat")), now = 250)

        assertThat(nowNext.current).isNull()
        assertThat(nowNext.next?.title).isEqualTo("Débat")
        assertThat(nowNext.progress(250)).isNull()
    }

    @Test
    fun `programmes are grouped by channel`() {
        val byChannel =
            NowNext.byChannel(
                listOf(program(100, 200, "A", "ch1"), program(100, 200, "B", "ch2")),
                now = 150,
            )

        assertThat(byChannel.getValue("ch2").current?.title).isEqualTo("B")
        assertThat(byChannel["ch3"]).isNull()
    }
}
