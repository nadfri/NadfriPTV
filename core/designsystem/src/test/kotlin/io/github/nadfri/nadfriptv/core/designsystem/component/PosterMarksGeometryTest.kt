package io.github.nadfri.nadfriptv.core.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PosterMarksGeometryTest {
    private val poster = Size(240f, 360f)
    private val spacing = MarkSpacing(inset = 6f, bottom = 8f, gap = 4f, padX = 5f, padY = 2f)

    @Test
    fun `the rating and the qualities under it are chips of one width, at the top right`() {
        val geometry =
            PosterMarksGeometry.of(poster, listOf(Size(14f, 15f), Size(24f, 15f)), emptyList(), spacing)

        assertThat(geometry.column.map { it.chip })
            .containsExactly(Rect(200f, 6f, 234f, 25f), Rect(200f, 29f, 234f, 48f))
            .inOrder()
        // Each text centred on its chip.
        assertThat(geometry.column.map { it.text }).containsExactly(Offset(210f, 8f), Offset(205f, 31f)).inOrder()
    }

    @Test
    fun `tags sit side by side at the bottom left, and what goes over them starts above`() {
        val geometry = PosterMarksGeometry.of(poster, emptyList(), listOf(Size(16f, 15f), Size(50f, 15f)), spacing)

        assertThat(geometry.tags.map { it.chip })
            .containsExactly(Rect(6f, 333f, 32f, 352f), Rect(36f, 333f, 96f, 352f))
            .inOrder()
        assertThat(geometry.tags.first().text).isEqualTo(Offset(11f, 335f))
        assertThat(geometry.tagsRoom).isEqualTo(8f + 19f + 4f)
    }

    @Test
    fun `without tags only the bottom margin is kept`() {
        assertThat(PosterMarksGeometry.of(poster, emptyList(), emptyList(), spacing).tagsRoom).isEqualTo(8f)
    }
}
