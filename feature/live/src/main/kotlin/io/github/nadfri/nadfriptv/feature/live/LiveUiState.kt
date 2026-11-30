package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.domain.browse.ChannelChoice
import io.github.nadfri.nadfriptv.core.domain.browse.MergedCategory
import io.github.nadfri.nadfriptv.core.domain.guide.NowNext
import io.github.nadfri.nadfriptv.core.model.EpgProgram
import io.github.nadfri.nadfriptv.core.model.Quality

@Immutable
data class LiveCategory(val key: String, val name: String)

@Immutable
data class ProgramInfo(val title: String, val startAt: Long, val endAt: Long, val description: String?)

/** One row of the channel list, with what it shows now. */
@Immutable
data class LiveChannel(
    val key: String,
    /** The variant to play, in the preferred quality. */
    val channelId: Long,
    val name: String,
    val number: Int?,
    val logoUrl: String?,
    val quality: Quality?,
    val current: ProgramInfo?,
    val next: ProgramInfo?,
    val progress: Float?,
)

@Immutable
data class LiveUiState(
    val loading: Boolean = true,
    val categories: List<LiveCategory> = emptyList(),
    val selectedCategory: String? = null,
    val channels: List<LiveChannel> = emptyList(),
    /** The channel shown in the preview panel: the focused one, else the first. */
    val preview: LiveChannel? = null,
) {
    val selectedName: String? get() = categories.firstOrNull { it.key == selectedCategory }?.name
}

/** The catalogue side of the screen, before the guide is added. */
internal data class LiveCatalog(
    val categories: List<MergedCategory> = emptyList(),
    val selected: MergedCategory? = null,
    val choices: List<ChannelChoice> = emptyList(),
    val loading: Boolean = true,
)

internal fun liveUiStateOf(
    catalog: LiveCatalog,
    programs: List<EpgProgram>,
    focusedKey: String?,
    now: Long,
): LiveUiState {
    val guide = NowNext.byChannel(programs, now)
    val channels = catalog.choices.map { it.toLiveChannel(guide[it.channel.epgChannelId] ?: NowNext.None, now) }
    return LiveUiState(
        loading = catalog.loading,
        categories = catalog.categories.map { LiveCategory(it.key, it.name) },
        selectedCategory = catalog.selected?.key,
        channels = channels,
        preview = channels.firstOrNull { it.key == focusedKey } ?: channels.firstOrNull(),
    )
}

private fun ChannelChoice.toLiveChannel(nowNext: NowNext, now: Long) =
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
    )

private fun EpgProgram.toInfo() = ProgramInfo(title, startAt, endAt, description)
