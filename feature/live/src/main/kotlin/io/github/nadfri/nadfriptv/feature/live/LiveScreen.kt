package io.github.nadfri.nadfriptv.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRemoteImage
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoom
import io.github.nadfri.nadfriptv.core.designsystem.focus.npFocusRoomPadding
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme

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
) {
    val firstChannel = remember { FocusRequester() }
    Row(
        modifier
            .fillMaxSize()
            .padding(horizontal = NpDimens.SpaceXl, vertical = NpDimens.SafeVertical),
        horizontalArrangement = Arrangement.spacedBy(NpDimens.SpaceXl),
    ) {
        CategoryColumn(state, onSelectCategory, Modifier.width(CategoryWidth).fillMaxHeight())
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

@Composable
private fun CategoryColumn(
    state: LiveUiState,
    onSelect: (String) -> Unit,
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
            items(state.categories, key = { it.key }, contentType = { "category" }) { category ->
                NpCategoryRow(
                    category.label(),
                    selected = category.key == state.selectedCategory,
                    onClick = { onSelect(category.key) },
                    favorite = category.isFavorites,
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

        LazyColumn(
            Modifier.npFocusRoom().focusRestorer(),
            contentPadding = npFocusRoomPadding(),
            verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs),
        ) {
            items(state.channels, key = { it.key }, contentType = { "channel" }) { channel ->
                val first = channel.key == state.channels.first().key
                NpChannelRow(
                    name = channel.name,
                    onClick = { actions.onPlay(channel.channelId) },
                    modifier =
                        Modifier
                            .then(if (first) Modifier.focusRequester(firstChannel) else Modifier)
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
        }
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
            // Favoris is listed even without any channel: an empty playlist says so first.
            state.categories.all { it.isFavorites } -> R.string.live_empty
            state.selected?.isFavorites == true -> R.string.live_empty_favorites
            else -> R.string.live_empty_category
        }
    Text(stringResource(empty), style = MaterialTheme.typography.bodyLarge, color = NpTheme.colors.textTertiary)
}

private val CategoryWidth = 160.dp
private val ChannelWidth = 320.dp
private val LogoWidth = 40.dp
private val LogoHeight = 28.dp

@Composable
private fun LiveCategory.label(): String = if (isFavorites) stringResource(R.string.live_favorites) else name
