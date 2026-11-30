package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.domain.categories.CategoryArrangement
import io.github.nadfri.nadfriptv.core.domain.quality.groupQualityVariants
import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.Quality

/** One entry of the category column: every quality variant of a provider category (SPEC-UX § 8). */
data class MergedCategory(val key: String, val name: String, val remoteIds: List<String>)

/**
 * One row of the channel list: the variant to play, picked by quality, its [quality] (null when the
 * name gives none) and the qualities on offer.
 */
data class ChannelChoice(
    val key: String,
    val name: String,
    val channel: Channel,
    val qualities: List<Quality>,
    val quality: Quality? = null,
)

object LiveBrowsing {
    /** « Sport HD » and « Sport FHD » become one « Sport », then the user's renaming, hiding and order apply. */
    fun categories(categories: List<Category>, settings: CategorySettings): List<MergedCategory> =
        CategoryArrangement
            .arrange(
                groupQualityVariants(categories) { it.name },
                settings,
                key = { it.key },
                name = { it.displayName },
            ).map { arranged ->
                MergedCategory(arranged.key, arranged.displayName, arranged.item.variants.map { it.first.remoteId })
            }

    /** One row per channel whatever its variants; the [preferred] quality if offered, else the best one. */
    fun channels(channels: List<Channel>, preferred: Quality): List<ChannelChoice> =
        groupQualityVariants(channels) { it.name }.map { group ->
            val picked = group.pick(preferred)
            val quality = group.variants.first { it.first === picked }.second
            ChannelChoice(group.key, group.displayName, picked, group.qualities, quality)
        }
}
