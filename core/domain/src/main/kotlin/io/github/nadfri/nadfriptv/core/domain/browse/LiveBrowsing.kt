package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.domain.categories.CategoryArrangement
import io.github.nadfri.nadfriptv.core.domain.quality.NameParser
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.Quality

/**
 * One entry of the category column. A provider category is one entry, named as the provider names it;
 * built-in entries (Favoris, Vus récemment, Nouveautés) hold no provider id.
 */
data class BrowseCategory(val key: String, val name: String, val remoteIds: List<String>) {
    companion object {
        /** The channels the user keeps, at the top of the column; its name is the screen's to write. */
        val Favorites = BrowseCategory(key = "@favorites", name = "", remoteIds = emptyList())

        /** What was played lately, under Favoris; named by the screen too. */
        val Recent = BrowseCategory(key = "@recent", name = "", remoteIds = emptyList())
    }
}

/** One row of the channel list: the channel as the provider names it, and the quality its name announces. */
data class ChannelChoice(
    val key: String,
    val name: String,
    val channel: Channel,
    val quality: Quality? = null,
)

object LiveBrowsing {
    /**
     * Every provider category on its own, quality variants included (« Sport HD » and « Sport FHD » stay
     * two entries), then the user's renaming, hiding and order.
     */
    fun categories(categories: List<Category>, settings: CategorySettings): List<BrowseCategory> =
        CategoryArrangement
            .arrange(categories, settings, key = { it.remoteId }, name = { it.name.trim() })
            .map { BrowseCategory(it.key, it.displayName, listOf(it.item.remoteId)) }

    /** One row per provider channel: « TF1 SD », « TF1 FHD » and « TF1 HEVC » are three rows. */
    fun channels(channels: List<Channel>): List<ChannelChoice> =
        channels.map { channel ->
            ChannelChoice(channel.id.toString(), channel.name.trim(), channel, NameParser.parse(channel.name).quality)
        }
}
