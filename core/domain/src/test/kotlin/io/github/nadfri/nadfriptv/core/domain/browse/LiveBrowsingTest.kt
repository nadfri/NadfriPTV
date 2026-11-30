package io.github.nadfri.nadfriptv.core.domain.browse

import com.google.common.truth.Truth.assertThat
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.model.StreamLocator
import org.junit.Test

/** SPEC-UX § 8 on the live screen: variants merged, user's arrangement applied, preferred quality picked. */
class LiveBrowsingTest {
    private fun category(
        remoteId: String,
        name: String,
    ) = Category(remoteId.toLong(), 1, ContentType.LIVE, remoteId, name, 0)

    private fun channel(id: Long, name: String) =
        Channel(id, 1, name, null, null, "1", null, StreamLocator.Direct("http://example.test/$id.ts"))

    @Test
    fun `spec 8 - quality variants of a category are one entry holding all their ids`() {
        val merged =
            LiveBrowsing.categories(
                listOf(category("1", "Sport HD"), category("2", "Info"), category("3", "Sport FHD")),
                CategorySettings(),
            )

        assertThat(merged.map { it.name }).containsExactly("Sport", "Info").inOrder()
        assertThat(merged.first().remoteIds).containsExactly("1", "3")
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
    fun `spec 8 - one row per channel, playing the preferred quality or the best one`() {
        val rows =
            LiveBrowsing.channels(
                listOf(
                    channel(1, "Stade 1 HD"),
                    channel(2, "Stade 1 FHD"),
                    channel(3, "Arena SD"),
                    channel(4, "Arena HD"),
                ),
                preferred = Quality.FHD,
            )

        assertThat(rows.map { it.name }).containsExactly("Stade 1", "Arena").inOrder()
        assertThat(rows[0].channel.id).isEqualTo(2)
        assertThat(rows[1].channel.id).isEqualTo(4)
        assertThat(rows[0].qualities).containsExactly(Quality.HD, Quality.FHD).inOrder()
        assertThat(rows.map { it.quality }).containsExactly(Quality.FHD, Quality.HD).inOrder()
    }
}
