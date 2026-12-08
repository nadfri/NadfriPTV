package io.github.nadfri.nadfriptv.core.domain.search

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.common.normalizedForMatching
import io.github.nadfri.nadfriptv.core.model.NO_LANGUAGE
import io.github.nadfri.nadfriptv.core.model.SearchKind
import io.github.nadfri.nadfriptv.core.model.SearchMatch
import io.github.nadfri.nadfriptv.core.model.SearchTab
import org.junit.Test

class SearchFacetsTest {
    private val french = CategoryFacts.of("FR ✪ Films")
    private val arabic = CategoryFacts.of("AR ❖ Films FHD")
    private val vip = CategoryFacts.of("VIP ❖ Films")

    private fun hit(
        id: Long,
        name: String,
        kind: SearchKind = SearchKind.MOVIE,
        category: CategoryFacts = french,
        rating: Float? = null,
        boosted: Boolean = false,
        query: String = "avatar",
    ) = SearchHit.of(
        SearchMatch(kind, id, name, null, rating, null, "c"),
        TitleFacts.of(name),
        category,
        query.normalizedForMatching(),
        boosted,
    )

    private fun ids(hits: List<SearchHit>) = hits.map { it.match.id }

    @Test
    fun `a title that starts with the text comes first, then one with a word that does, then the rest`() {
        val hits =
            listOf(
                hit(1, "FR ✪ The Avatars", rating = 9f),
                hit(2, "FR ✪ Avatar - 2009", rating = 7f),
                hit(3, "FR ✪ Making-of Avatar", rating = 8f),
                hit(4, "FR ✪ Avatarium", rating = 6f),
            ).sortedWith(SearchRanking.order)

        assertThat(ids(hits)).containsExactly(2L, 4L, 1L, 3L).inOrder()
    }

    @Test
    fun `among equals, favourites and titles played come first, then the best rated`() {
        val hits =
            listOf(
                hit(1, "Avatar 1", rating = 9f),
                hit(2, "Avatar 2", rating = 5f, boosted = true),
                hit(3, "Avatar 3", rating = 7f),
            ).sortedWith(SearchRanking.order)

        assertThat(ids(hits)).containsExactly(2L, 1L, 3L).inOrder()
    }

    @Test
    fun `accents and case do not change the order`() {
        val hit = hit(1, "Élite", query = "eli")
        assertThat(hit.tier).isEqualTo(SearchRanking.STARTS)
    }

    @Test
    fun `the tabs count the results of every language and quality kept`() {
        val hits =
            listOf(
                hit(1, "Avatar", category = french),
                hit(2, "Avatar", kind = SearchKind.SERIES, category = french),
                hit(3, "Avatar", kind = SearchKind.CHANNEL, category = arabic),
            )
        val facets = SearchFacets.of(hits, SearchFilters(SearchTab.MOVIES, languages = setOf("fr")))

        assertThat(ids(facets.shown)).containsExactly(1L)
        assertThat(facets.tabCounts)
            .containsExactly(SearchTab.ALL, 2, SearchTab.CHANNELS, 0, SearchTab.MOVIES, 1, SearchTab.SERIES, 1)
    }

    @Test
    fun `the language panel lists the languages of the results, with their count`() {
        val hits =
            listOf(
                hit(1, "Avatar", category = arabic),
                hit(2, "Avatar", category = arabic),
                hit(3, "Avatar", category = vip),
            )
        val facets = SearchFacets.of(hits, SearchFilters(languages = setOf("fr")))

        assertThat(facets.languages).containsExactly("ar" to 2, NO_LANGUAGE to 1).inOrder()
        assertThat(facets.shown).isEmpty()
        assertThat(facets.otherLanguages).isEqualTo(3)
    }

    @Test
    fun `showing the other languages keeps every result without changing the choice`() {
        val hits = listOf(hit(1, "Avatar", category = arabic), hit(2, "Avatar", category = french))
        val facets = SearchFacets.of(hits, SearchFilters(languages = setOf("fr"), allLanguages = true))

        assertThat(ids(facets.shown)).containsExactly(1L, 2L)
    }

    @Test
    fun `a title keeps its own quality, else takes its category's, and HEVC counts apart`() {
        val hits =
            listOf(
                hit(1, "Avatar 4K", category = arabic),
                hit(2, "Avatar", category = arabic),
                hit(3, "Avatar HEVC", category = arabic),
                hit(4, "Avatar", category = french),
            )
        val all = SearchFacets.of(hits, SearchFilters(languages = setOf("ar", "fr")))

        assertThat(all.qualities)
            .containsExactly(SearchQuality.UHD to 1, SearchQuality.FHD to 1, SearchQuality.HEVC to 1)
            .inOrder()

        val fhdAndUp =
            SearchFacets.of(
                hits,
                SearchFilters(languages = setOf("ar", "fr"), qualities = SearchQuality.FHD_AND_UP),
            )
        assertThat(ids(fhdAndUp.shown)).containsExactly(1L, 2L)
        // A quality filter keeps counting the boxes as if it were not there.
        assertThat(fhdAndUp.qualities).isEqualTo(all.qualities)
    }
}
