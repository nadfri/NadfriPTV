package io.github.nadfri.nadfriptv.core.domain.title

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NewTitleTest {
    private val now = 100 * NewTitle.WINDOW_MS

    @Test
    fun `added this week is new, a week ago is not`() {
        assertThat(NewTitle.isNew(now - NewTitle.WINDOW_MS + 1, now)).isTrue()
        assertThat(NewTitle.isNew(now - NewTitle.WINDOW_MS, now)).isFalse()
    }

    @Test
    fun `without a date a title is never new, ahead of our clock it is`() {
        assertThat(NewTitle.isNew(null, now)).isFalse()
        assertThat(NewTitle.isNew(now + 1_000, now)).isTrue()
    }
}
