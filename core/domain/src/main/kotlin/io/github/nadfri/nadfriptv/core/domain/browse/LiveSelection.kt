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
         * When [favorites] is supplied (live TV), its category stays on top even when empty, and so does
         * [recent] under it.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        fun of(
            categories: Flow<List<Category>>,
            settings: Flow<CategorySettings>,
            selectedKey: Flow<String?>,
            preferred: Quality,
            favorites: Flow<List<Channel>>? = null,
            recent: Flow<List<Channel>>? = null,
            channelsOf: (remoteIds: List<String>) -> Flow<List<Channel>>,
        ): Flow<LiveSelection> =
            combine(
                combine(categories, settings, LiveBrowsing::categories),
                favorites?.map { it.isNotEmpty() }?.distinctUntilChanged() ?: flowOf(false),
                selectedKey,
            ) { arranged, hasFavorites, key ->
                val all = builtIn(favorites, recent) + arranged
                val initial =
                    if (hasFavorites) {
                        MergedCategory.Favorites
                    } else {
                        arranged.firstOrNull()
                            ?: all.firstOrNull()
                    }
                Triple(all, key, initial)
            }.runningFold<_, Pair<List<MergedCategory>, MergedCategory?>?>(null) { previous, (all, key, initial) ->
                // Keeping a first channel must not take the user away from the category on screen.
                val shown = previous?.second?.takeIf { it in all }
                all to (all.firstOrNull { it.key == key } ?: shown ?: initial)
            }.filterNotNull()
                .distinctUntilChanged()
                .flatMapLatest { (all, selected) ->
                    val channels =
                        when (selected) {
                            null -> return@flatMapLatest flowOf(LiveSelection(all, loading = false))
                            MergedCategory.Favorites -> requireNotNull(favorites)
                            MergedCategory.Recent -> requireNotNull(recent)
                            else -> channelsOf(selected.remoteIds)
                        }
                    channels.map { LiveSelection(all, selected, LiveBrowsing.channels(it, preferred), loading = false) }
                }

        private fun builtIn(favorites: Flow<List<Channel>>?, recent: Flow<List<Channel>>?) =
            listOfNotNull(
                MergedCategory.Favorites.takeIf { favorites != null },
                MergedCategory.Recent.takeIf { recent != null },
            )
    }
}
