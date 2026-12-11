package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpCategoryRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpChannelRow
import io.github.nadfri.nadfriptv.core.designsystem.component.NpIcons
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.core.ui.PAGE_UPDATE_ROW
import io.github.nadfri.nadfriptv.core.ui.PageUpdateRow
import kotlinx.coroutines.flow.first

/**
 * TV en direct (SPEC-UX screen 04), without state: categories, channels of the selected category,
 * and the preview of the focused channel. Three vertical columns; nothing scrolls sideways.
 */
@Composable
fun LiveScreen(
    state: LiveUiState,
    onSelectCategory: (String) -> Unit,
    onFocusChannel: (String) -> Unit,
    onPlay: (channelId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onToggleFavorite: (channelId: Long) -> Unit = {},
    video: LiveVideoPreview? = null,
    onSearch: (() -> Unit)? = null,
    /** « Mettre à jour » at the top of the categories, for the channels alone; null shows no such row. */
    onUpdate: (() -> Unit)? = null,
) {
    val firstChannel = remember { FocusRequester() }
    Row(
        modifier
            .fillMaxSize()
            .padding(ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
    ) {
        CategoryColumn(
            state,
            CategoryActions(onSelectCategory, onSearch, onUpdate),
            Modifier.width(NpDimens.CategoryColumnWidth).fillMaxHeight(),
        )
        ChannelColumn(
            state,
            ChannelActions(onFocusChannel, onPlay, onToggleFavorite, video?.channelId),
            firstChannel,
            Modifier.width(ChannelWidth).fillMaxHeight(),
        )
        val playing = state.channels.firstOrNull { it.channelId == video?.channelId }
        (playing ?: state.preview)?.let { LivePreview(it, Modifier.weight(1f), video) }
    }
    val hasChannels = state.channels.isNotEmpty()
    LaunchedEffect(hasChannels) {
        // Land on the first channel when the screen opens: watching is what people come for.
        if (hasChannels) firstChannel.requestFocus()
    }
}

/** What the category column does: pick a category, search, update the channels. */
private class CategoryActions(
    val onSelect: (String) -> Unit,
    val onSearch: (() -> Unit)?,
    val onUpdate: (() -> Unit)?,
)

@Composable
private fun CategoryColumn(
    state: LiveUiState,
    actions: CategoryActions,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
        Text(
            stringResource(R.string.live_title),
            style = MaterialTheme.typography.headlineLarge,
            color = NpTheme.colors.textPrimary,
        )
        LazyColumn(
            Modifier.npFocusRoom().focusRestorer(),
            contentPadding = npFocusRoomPadding(),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        ) {
            actions.onUpdate?.let { update ->
                item(key = PAGE_UPDATE_ROW, contentType = PAGE_UPDATE_ROW) { PageUpdateRow(state.update, update) }
            }
            actions.onSearch?.let { search ->
                item(key = SEARCH_ROW, contentType = SEARCH_ROW) {
                    NpCategoryRow(
                        stringResource(R.string.live_search),
                        selected = false,
                        onClick = search,
                        icon = NpIcons.Search,
                    )
                }
            }
            items(state.categories, key = { it.key }, contentType = { "category" }) { category ->
                NpCategoryRow(
                    category.label(),
                    selected = category.key == state.selectedCategory,
                    onClick = { actions.onSelect(category.key) },
                    icon = category.icon(),
                )
            }
        }
    }
}

@Composable
private fun ChannelColumn(
    state: LiveUiState,
    actions: ChannelActions,
    firstChannel: FocusRequester,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceL)) {
        val title =
            state.selected?.label()?.let {
                pluralStringResource(R.plurals.live_channel_count, state.channels.size, it, state.channels.size)
            }
        Text(title.orEmpty(), style = MaterialTheme.typography.headlineMedium, color = NpTheme.colors.textSecondary)
        if (!state.loading && state.channels.isEmpty()) {
            EmptyChannels(state)
        }

        val list = rememberLazyListState()
        val playingRow = remember { FocusRequester() }
        FollowPlayingChannel(list, state.channels.indexOfFirst { it.channelId == actions.playingChannelId }, playingRow)
        LazyColumn(
            Modifier.npFocusRoom().focusRestorer(),
            state = list,
            contentPadding = npFocusRoomPadding(),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        ) {
            items(state.channels, key = { it.key }, contentType = { "channel" }) { channel ->
                val first = firstChannel.takeIf { channel.key == state.channels.first().key }
                val playing = playingRow.takeIf { channel.channelId == actions.playingChannelId }
                ChannelItem(channel, actions, listOfNotNull(first, playing))
            }
        }
    }
}

@Composable
private fun ChannelItem(channel: LiveChannel, actions: ChannelActions, requesters: List<FocusRequester>) {
    NpChannelRow(
        name = channel.name,
        onClick = { actions.onPlay(channel.channelId) },
        modifier =
            requesters
                .fold(Modifier as Modifier) { modifier, requester -> modifier.focusRequester(requester) }
                .onFocusChanged { if (it.isFocused) actions.onFocus(channel.key) },
        number = channel.number?.toString(),
        program = channel.current?.title,
        progress = channel.progress,
        playing = channel.channelId == actions.playingChannelId,
        favorite = channel.favorite,
        onLongClick = { actions.onToggleFavorite(channel.channelId) },
        logo = { NpRemoteImage(channel.logoUrl, LogoWidth, LogoHeight, contentScale = ContentScale.Fit) },
    )
}

/**
 * Puts the focus on the channel playing when it changes: back from a full screen where the user zapped,
 * the list shows where they are now rather than where they left.
 */
@Composable
private fun FollowPlayingChannel(list: LazyListState, index: Int, row: FocusRequester) {
    LaunchedEffect(index) {
        if (index < 0) return@LaunchedEffect
        if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) list.scrollToItem(index)
        snapshotFlow { list.layoutInfo.visibleItemsInfo.any { it.index == index } }.first { it }
        row.requestFocus()
    }
}

@Immutable
private class ChannelActions(
    val onFocus: (String) -> Unit,
    val onPlay: (Long) -> Unit,
    val onToggleFavorite: (Long) -> Unit,
    val playingChannelId: Long?,
)

@Composable
private fun EmptyChannels(state: LiveUiState) {
    val empty =
        when {
            // Favoris and Vus récemment are listed even without any channel: an empty playlist says so first.
            state.categories.all { it.isBuiltIn } -> R.string.live_empty
            state.selected?.isFavorites == true -> R.string.live_empty_favorites
            state.selected?.isRecent == true -> R.string.live_empty_recent
            else -> R.string.live_empty_category
        }
    Text(stringResource(empty), style = MaterialTheme.typography.bodyLarge, color = NpTheme.colors.textTertiary)
}

private val ChannelWidth = 320.dp
private val LogoWidth = 40.dp
private val LogoHeight = 28.dp

/** Favoris and Vus récemment wear an icon before their name, like Rechercher; provider categories none. */
private fun LiveCategory.icon() =
    when {
        isFavorites -> NpIcons.Heart
        isRecent -> NpIcons.Clock
        else -> null
    }

@Composable
private fun LiveCategory.label(): String =
    when {
        isFavorites -> stringResource(R.string.live_favorites)
        isRecent -> stringResource(R.string.live_recent)
        else -> name
    }

/** Little room on the left, next to the rail: the category column takes it. */
private val ScreenPadding =
    PaddingValues(
        start = NpDimens.SpaceS,
        end = NpDimens.SpaceXl,
        top = NpDimens.SafeVertical,
        bottom = NpDimens.SafeVertical,
    )

private const val SEARCH_ROW = "search"
