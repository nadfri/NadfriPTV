package io.github.nadfri.nadfriptv.core.domain.browse

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

class LiveSelectionTest {
    private val categories =
        flowOf(
            listOf(
                Category(1, 1, ContentType.LIVE, "10", "Sport HD", 0),
                Category(2, 1, ContentType.LIVE, "11", "Sport FHD", 1),
                Category(3, 1, ContentType.LIVE, "20", "Info", 2),
            ),
        )
    private val channels =
        listOf(
            channel(1, "Stade 1 HD", "10"),
            channel(2, "Stade 1 FHD", "11"),
            channel(3, "Info 24", "20"),
        )
    private val requested = mutableListOf<List<String>>()

    private fun channel(id: Long, name: String, category: String) =
        Channel(id, 1, name, null, null, category, null, StreamLocator.Direct("http://example.test/$id"))

    private fun selection(
        settings: CategorySettings = CategorySettings(),
        key: String? = null,
        favorites: List<Channel>? = null,
        recent: List<Channel>? = null,
    ) = LiveSelection.of(
        categories,
        flowOf(settings),
        MutableStateFlow(key),
        Quality.FHD,
        favorites?.let { flowOf(it) },
        recent?.let { flowOf(it) },
    ) { ids ->
        requested += ids
        flowOf(channels).map { all -> all.filter { it.categoryRemoteId in ids } }
    }

    @Test
    fun `the first category is selected and its variants are read together`() =
        runTest {
            val state = selection().first()

            assertThat(state.selected?.name).isEqualTo("Sport")
            assertThat(
                state.channels
                    .single()
                    .channel.id,
            ).isEqualTo(2)
            assertThat(requested.single()).containsExactly("10", "11")
        }

    @Test
    fun `a chosen category wins, and an unknown key falls back to the first`() =
        runTest {
            val info =
                selection()
                    .first()
                    .categories
                    .last()
                    .key

            assertThat(
                selection(key = info)
                    .first()
                    .channels
                    .single()
                    .name,
            ).isEqualTo("Info 24")
            assertThat(selection(key = "gone").first().selected?.name).isEqualTo("Sport")
        }

    @Test
    fun `when every category is hidden nothing is selected`() =
        runTest {
            val keys =
                selection()
                    .first()
                    .categories
                    .map { it.key }
                    .toSet()

            val state = selection(CategorySettings(hidden = keys)).first()

            assertThat(state.selected).isNull()
            assertThat(state.loading).isFalse()
            assertThat(state.channels).isEmpty()
        }

    @Test
    fun `kept channels make a Favoris category, first and selected by default`() =
        runTest {
            val state = selection(favorites = listOf(channels[2], channels[0])).first()

            assertThat(state.categories.first()).isEqualTo(MergedCategory.Favorites)
            assertThat(state.selected).isEqualTo(MergedCategory.Favorites)
            assertThat(state.channels.map { it.channel.id }).containsExactly(3L, 1L).inOrder()
            assertThat(requested).isEmpty()
        }

    @Test
    fun `the empty Favoris category stays visible and selectable on live TV`() =
        runTest {
            val state = selection(key = MergedCategory.Favorites.key, favorites = emptyList()).first()

            assertThat(state.categories.first()).isEqualTo(MergedCategory.Favorites)
            assertThat(state.selected).isEqualTo(MergedCategory.Favorites)
            assertThat(state.channels).isEmpty()
            assertThat(requested).isEmpty()
        }

    @Test
    fun `channels played lately make Vus recemment, under Favoris, latest first`() =
        runTest {
            val state =
                selection(
                    key = MergedCategory.Recent.key,
                    favorites = emptyList(),
                    recent = listOf(channels[2], channels[0]),
                ).first()

            assertThat(
                state.categories.take(2),
            ).containsExactly(MergedCategory.Favorites, MergedCategory.Recent).inOrder()
            assertThat(state.selected).isEqualTo(MergedCategory.Recent)
            assertThat(state.channels.map { it.channel.id }).containsExactly(3L, 1L).inOrder()
            assertThat(requested).isEmpty()
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `keeping a first channel does not leave the category on screen`() =
        runTest {
            val kept = MutableStateFlow(emptyList<Channel>())
            val settings = flowOf(CategorySettings())
            val listing =
                LiveSelection.of(categories, settings, flowOf(null), Quality.FHD, kept) { ids ->
                    flowOf(channels.filter { it.categoryRemoteId in ids })
                }
            val shown = mutableListOf<String?>()
            backgroundScope.launch { listing.collect { shown += it.selected?.name } }
            runCurrent()
            kept.value = listOf(channels[2])
            runCurrent()

            assertThat(shown).containsExactly("Sport")
        }
}
