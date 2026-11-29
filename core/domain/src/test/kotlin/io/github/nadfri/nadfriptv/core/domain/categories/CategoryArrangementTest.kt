package io.github.nadfri.nadfriptv.core.domain.categories

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import org.junit.Test

/** SPEC-UX § 8: categories can be renamed, hidden and reordered. */
class CategoryArrangementTest {
    private val provider = listOf("sport", "news", "kids", "movies")

    private fun arrange(settings: CategorySettings, includeHidden: Boolean = false) =
        CategoryArrangement.arrange(provider, settings, key = { it }, name = { it.uppercase() }, includeHidden)

    @Test
    fun `without settings, the provider's order and names`() {
        assertThat(
            arrange(CategorySettings()).map { it.displayName },
        ).containsExactly("SPORT", "NEWS", "KIDS", "MOVIES")
            .inOrder()
    }

    @Test
    fun `spec 8 - rename a category, a blank name restores it`() {
        val renamed = CategoryArrangement.rename(CategorySettings(), "kids", "  Enfants ")
        assertThat(arrange(renamed).first { it.key == "kids" }.displayName).isEqualTo("Enfants")

        val restored = CategoryArrangement.rename(renamed, "kids", " ")
        assertThat(arrange(restored).first { it.key == "kids" }.displayName).isEqualTo("KIDS")
    }

    @Test
    fun `spec 8 - hidden categories disappear from screens but stay in the settings list`() {
        val settings = CategoryArrangement.setHidden(CategorySettings(), "news", hidden = true)

        assertThat(arrange(settings).map { it.key }).doesNotContain("news")
        assertThat(arrange(settings, includeHidden = true).single { it.key == "news" }.hidden).isTrue()
        assertThat(arrange(CategoryArrangement.setHidden(settings, "news", hidden = false)).map { it.key })
            .contains("news")
    }

    @Test
    fun `spec 8 - reorder, and the order survives a category added later`() {
        val displayed = arrange(CategorySettings(), includeHidden = true).map { it.key }
        val moved = CategoryArrangement.move(CategorySettings(), displayed, "movies", offset = -3)

        assertThat(arrange(moved).map { it.key }).containsExactly("movies", "sport", "news", "kids").inOrder()

        val afterSync =
            CategoryArrangement.arrange(provider + "music", moved, key = { it }, name = { it })
        assertThat(afterSync.map { it.key }).containsExactly("movies", "sport", "news", "kids", "music").inOrder()
    }

    @Test
    fun `a move past the ends stays at the ends, an unknown key changes nothing`() {
        val displayed = provider

        assertThat(CategoryArrangement.move(CategorySettings(), displayed, "sport", offset = -1).order.first())
            .isEqualTo("sport")
        assertThat(CategoryArrangement.move(CategorySettings(), displayed, "kids", offset = 5).order.last())
            .isEqualTo("kids")
        assertThat(CategoryArrangement.move(CategorySettings(), displayed, "gone", offset = 1))
            .isEqualTo(CategorySettings())
    }
}
