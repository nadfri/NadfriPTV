package io.github.nadfri.nadfriptv.core.domain.browse

import io.github.nadfri.nadfriptv.core.model.Category
import io.github.nadfri.nadfriptv.core.model.CategorySettings
import io.github.nadfri.nadfriptv.core.model.Channel
import io.github.nadfri.nadfriptv.core.model.Quality
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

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
         * ([selectedKey], or the first one when it is null or gone), and lists its channels.
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        fun of(
            categories: Flow<List<Category>>,
            settings: Flow<CategorySettings>,
            selectedKey: Flow<String?>,
            preferred: Quality,
            channelsOf: (remoteIds: List<String>) -> Flow<List<Channel>>,
        ): Flow<LiveSelection> =
            combine(combine(categories, settings, LiveBrowsing::categories), selectedKey) { all, key ->
                all to (all.firstOrNull { it.key == key } ?: all.firstOrNull())
            }.distinctUntilChanged()
                .flatMapLatest { (all, selected) ->
                    if (selected == null) {
                        flowOf(LiveSelection(all, loading = false))
                    } else {
                        channelsOf(selected.remoteIds).map { channels ->
                            LiveSelection(all, selected, LiveBrowsing.channels(channels, preferred), loading = false)
                        }
                    }
                }
    }
}
