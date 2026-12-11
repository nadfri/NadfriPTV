package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.browse.BrowseCategory
import io.github.nadfri.nadfriptv.core.domain.browse.ChannelChoice
import io.github.nadfri.nadfriptv.core.domain.browse.LiveSelection
import io.github.nadfri.nadfriptv.core.domain.guide.NowNext
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.ui.PageUpdate

/**
 * A category of the column; [isFavorites] is the kept channels and [isRecent] the ones played lately,
 * both named by the screen.
 */
@Immutable
data class LiveCategory(
    val key: String,
    val name: String,
    val isFavorites: Boolean = false,
    val isRecent: Boolean = false,
) {
    /** Listed by the app itself, whatever the playlist holds. */
    val isBuiltIn: Boolean get() = isFavorites || isRecent
}

@Immutable
data class ProgramInfo(val title: String, val startAt: Long, val endAt: Long, val description: String?)

/** One row of the channel list, with what it shows now. */
@Immutable
data class LiveChannel(
    val key: String,
    /** The provider channel this row plays. */
    val channelId: Long,
    val name: String,
    val number: Int?,
    val logoUrl: String?,
    val quality: Quality?,
    val current: ProgramInfo?,
    val next: ProgramInfo?,
    val progress: Float?,
    /** Kept in Favoris: a heart after the name. */
    val favorite: Boolean = false,
)

@Immutable
data class LiveUiState(
    val loading: Boolean = true,
    val categories: List<LiveCategory> = emptyList(),
    val selectedCategory: String? = null,
    val channels: List<LiveChannel> = emptyList(),
    /** The channel shown in the preview panel: the focused one, else the first. */
    val preview: LiveChannel? = null,
    /** The « Mettre à jour » row: channels alone. */
    val update: PageUpdate = PageUpdate.Idle(lastSyncAt = null, now = 0),
) {
    val selected: LiveCategory? get() = categories.firstOrNull { it.key == selectedCategory }

    val selectedName: String? get() = selected?.name
}

/** The screen without the focus: the preview is the first channel until [previewing] picks another. */
internal fun liveUiStateOf(
    catalog: LiveSelection,
    programs: List<EpgProgram>,
    now: Long,
    favoriteIds: Set<Long> = emptySet(),
): LiveUiState {
    val guide = NowNext.byChannel(programs, now)
    val channels =
        catalog.channels.map {
            it.toLiveChannel(guide[it.channel.epgChannelId] ?: NowNext.None, now, it.channel.id in favoriteIds)
        }
    return LiveUiState(
        loading = catalog.loading,
        categories =
            catalog.categories.map {
                LiveCategory(it.key, it.name, it == BrowseCategory.Favorites, it == BrowseCategory.Recent)
            },
        selectedCategory = catalog.selected?.key,
        channels = channels,
        preview = channels.firstOrNull(),
    )
}

/** The focused channel in the preview panel; the list itself is kept as it is. */
internal fun LiveUiState.previewing(focusedKey: String?): LiveUiState =
    copy(preview = channels.firstOrNull { it.key == focusedKey } ?: channels.firstOrNull())

private fun ChannelChoice.toLiveChannel(nowNext: NowNext, now: Long, favorite: Boolean) =
    LiveChannel(
        key = key,
        channelId = channel.id,
        name = name,
        number = channel.number,
        logoUrl = channel.logoUrl,
        quality = quality,
        current = nowNext.current?.toInfo(),
        next = nowNext.next?.toInfo(),
        progress = nowNext.progress(now),
        favorite = favorite,
    )

private fun EpgProgram.toInfo() = ProgramInfo(title, startAt, endAt, description)
