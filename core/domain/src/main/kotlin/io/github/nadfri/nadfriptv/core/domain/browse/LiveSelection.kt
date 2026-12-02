package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.Quality
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold

/** The category column and the channels of the selected category (live TV and TV guide). */
data class LiveSelection(
    val categories: List<MergedCategory> = emptyList(),
    val selected: MergedCategory? = null,
    val channels: List<ChannelChoice> = emptyList(),
    val loading: Boolean = true,
) {
    companion object {
        val Empty = LiveSelection(loading = false)

        /**
         * Follows the provider's categories, the user's arrangement and the chosen category
         * ([selectedKey]; else the one on screen, or the first), and lists its channels.
         * Kept channels ([favorites]) come first as [MergedCategory.Favorites], shown only when there are some.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        fun of(
            categories: Flow<List<Category>>,
            settings: Flow<CategorySettings>,
            selectedKey: Flow<String?>,
            preferred: Quality,
            favorites: Flow<List<Channel>> = flowOf(emptyList()),
            channelsOf: (remoteIds: List<String>) -> Flow<List<Channel>>,
        ): Flow<LiveSelection> =
            combine(
                combine(categories, settings, LiveBrowsing::categories),
                favorites.map { it.isNotEmpty() }.distinctUntilChanged(),
                selectedKey,
            ) { arranged, hasFavorites, key ->
                (if (hasFavorites) listOf(MergedCategory.Favorites) + arranged else arranged) to key
            }.runningFold(null as Pair<List<MergedCategory>, MergedCategory?>?) { previous, (all, key) ->
                // Without a chosen key, the category on screen stays while it exists (a first kept channel
                // adds Favoris on top, which must not take the screen).
                val shown = previous?.second?.takeIf { it in all }
                all to (all.firstOrNull { it.key == key } ?: shown ?: all.firstOrNull())
            }.filterNotNull()
                .distinctUntilChanged()
                .flatMapLatest { (all, selected) ->
                    val channels =
                        when (selected) {
                            null -> return@flatMapLatest flowOf(LiveSelection(all, loading = false))
                            MergedCategory.Favorites -> favorites
                            else -> channelsOf(selected.remoteIds)
                        }
                    channels.map { LiveSelection(all, selected, LiveBrowsing.channels(it, preferred), loading = false) }
                }
    }
}
