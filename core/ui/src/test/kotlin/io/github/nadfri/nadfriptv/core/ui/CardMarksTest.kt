package io.github.nadfri.nadfriptv.core.ui

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.designsystem.component.NpMark
import org.junit.Test

class CardMarksTest {
    private val texts = PosterTexts("Nouveau", "–", "FR") { "$it saisons" }

    @Test
    fun `a name gives its quality and language, the interface language is not written`() {
        val foreign = texts.cardMarks("7,9", NameMarks.of("EN ★ The Night Shift [4K]"), seasonCount = 3)
        val french = texts.cardMarks("7,9", NameMarks.of("FR ★ Silence radio"), seasonCount = null)

        assertThat(foreign.qualities).containsExactly(NpMark("4K", highlighted = true))
        assertThat(foreign.tags).containsExactly("EN", "3 saisons").inOrder()
        assertThat(french.tags).isEmpty()
    }

    @Test
    fun `without a rating a quality keeps its place under a placeholder, a plain title shows nothing`() {
        assertThat(texts.cardMarks(null, NameMarks.of("Silence radio [FHD]"), null).rating).isEqualTo("–")
        assertThat(texts.cardMarks(null, NameMarks.of("Silence radio"), null).rating).isNull()
    }
}
