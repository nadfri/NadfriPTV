package io.github.nadfri.nadfriptv.core.domain.browse

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import org.junit.Test

/** SPEC-UX § 8 on the live screen: every provider category and channel on its own, user's arrangement applied. */
class LiveBrowsingTest {
    private fun category(
        remoteId: String,
        name: String,
    ) = Category(remoteId.toLong(), 1, ContentType.LIVE, remoteId, name, 0)

    private fun channel(id: Long, name: String) =
        Channel(id, 1, name, null, null, "1", null, StreamLocator.Direct("http://example.test/$id.ts"))

    @Test
    fun `quality variants of a category stay separate entries, named as the provider names them`() {
        val categories =
            LiveBrowsing.categories(
                listOf(category("1", "Sport HD"), category("2", "Info"), category("3", "Sport FHD")),
                CategorySettings(),
            )

        assertThat(categories.map { it.name }).containsExactly("Sport HD", "Info", "Sport FHD").inOrder()
        assertThat(categories.map { it.remoteIds }).containsExactly(listOf("1"), listOf("2"), listOf("3")).inOrder()
    }

    @Test
    fun `spec 8 - renamed, hidden and reordered categories follow the user's settings`() {
        val categories = listOf(category("1", "Sport HD"), category("2", "Info"), category("3", "Kids"))
        val sportKey = LiveBrowsing.categories(categories, CategorySettings()).first().key
        val infoKey = LiveBrowsing.categories(categories, CategorySettings())[1].key
        val kidsKey = LiveBrowsing.categories(categories, CategorySettings())[2].key

        val merged =
            LiveBrowsing.categories(
                categories,
                CategorySettings(order = listOf(kidsKey), hidden = setOf(infoKey), renamed = mapOf(sportKey to "Foot")),
            )

        assertThat(merged.map { it.name }).containsExactly("Kids", "Foot").inOrder()
    }

    @Test
    fun `one row per provider channel, with the quality its name announces`() {
        val rows =
            LiveBrowsing.channels(
                listOf(
                    channel(1, "Stade 1 HD"),
                    channel(2, "Stade 1 FHD"),
                    channel(3, "TF1 HEVC"),
                    channel(4, "Arena"),
                ),
            )

        assertThat(rows.map { it.name }).containsExactly("Stade 1 HD", "Stade 1 FHD", "TF1 HEVC", "Arena").inOrder()
        assertThat(rows.map { it.channel.id }).containsExactly(1L, 2L, 3L, 4L).inOrder()
        assertThat(rows.map { it.quality }).containsExactly(Quality.HD, Quality.FHD, null, null).inOrder()
    }
}
