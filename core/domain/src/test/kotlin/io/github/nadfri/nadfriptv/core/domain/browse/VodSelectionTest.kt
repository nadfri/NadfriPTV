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
    fun `quality variants make one category and the first one is selected`() =
        runTest {
            val state = selection().first()

            assertThat(state.categories.map { it.name }).containsExactly("Action", "Thriller").inOrder()
            assertThat(state.selected?.remoteIds).containsExactly("10", "11")
        }

    @Test
    fun `the chosen category stays selected, a hidden one is skipped`() =
        runTest {
            val first = selection().first()
            val thriller = first.categories.last().key

            assertThat(selection(key = thriller).first().selected?.name).isEqualTo("Thriller")

            val hidden = selection(CategorySettings(hidden = setOf(thriller)), key = thriller).first()
            assertThat(hidden.selected?.name).isEqualTo("Action")
        }

    @Test
    fun `renamed categories keep their selection`() =
        runTest {
            val key =
                selection()
                    .first()
                    .categories
                    .first()
                    .key

            val state = selection(CategorySettings(renamed = mapOf(key to "Films d'action")), key = key).first()

            assertThat(state.selected?.name).isEqualTo("Films d'action")
        }
}
