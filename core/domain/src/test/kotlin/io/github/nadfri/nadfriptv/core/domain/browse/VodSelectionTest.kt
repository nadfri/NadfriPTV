package io.github.nadfri.nadfriptv.core.domain.browse

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.ContentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class VodSelectionTest {
    private val categories =
        flowOf(
            listOf(
                Category(1, 1, ContentType.MOVIE, "10", "Action HD", 0),
                Category(2, 1, ContentType.MOVIE, "11", "Action 4K", 1),
                Category(3, 1, ContentType.MOVIE, "20", "Thriller", 2),
            ),
        )

    private fun selection(settings: CategorySettings = CategorySettings(), key: String? = null) =
        VodSelection.of(categories, flowOf(settings), MutableStateFlow(key))

    @Test
    fun `quality variants stay separate categories and Nouveautés is selected by default`() =
        runTest {
            val state = selection().first()

            assertThat(
                state.categories.drop(3).map { it.name },
            ).containsExactly("Action HD", "Action 4K", "Thriller").inOrder()
            assertThat(state.selected).isEqualTo(VodSelection.Newest)
        }

    @Test
    fun `the chosen category stays selected, a hidden one falls back to Nouveautés`() =
        runTest {
            val first = selection().first()
            val thriller = first.categories.last().key

            assertThat(selection(key = thriller).first().selected?.name).isEqualTo("Thriller")

            val hidden = selection(CategorySettings(hidden = setOf(thriller)), key = thriller).first()
            assertThat(hidden.selected).isEqualTo(VodSelection.Newest)
        }

    @Test
    fun `renamed categories keep their selection`() =
        runTest {
            val key =
                selection()
                    .first()
                    .categories[3]
                    .key

            val state = selection(CategorySettings(renamed = mapOf(key to "Films d'action")), key = key).first()

            assertThat(state.selected?.name).isEqualTo("Films d'action")
        }

    @Test
    fun `Favoris, Vus recemment and Nouveautes come first, in that order`() =
        runTest {
            val state = selection().first()

            assertThat(state.categories.take(3))
                .containsExactly(BrowseCategory.Favorites, BrowseCategory.Recent, VodSelection.Newest)
                .inOrder()
        }

    @Test
    fun `without provider categories the catalog is empty though the built-in categories are listed`() =
        runTest {
            val empty = VodSelection.of(flowOf(emptyList()), flowOf(CategorySettings()), MutableStateFlow(null)).first()

            assertThat(empty.categories).hasSize(3)
            assertThat(empty.catalogEmpty).isTrue()
            assertThat(selection().first().catalogEmpty).isFalse()
        }
}
