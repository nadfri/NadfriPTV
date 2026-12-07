package io.github.nadfri.nadfriptv.feature.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.nadfri.nadfriptv.core.designsystem.component.NpRadioRow
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpDimens
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerOverlay
import io.github.nadfri.nadfriptv.feature.player.R
import kotlinx.coroutines.flow.first

@Composable
internal fun ChannelPanel(overlay: PlayerOverlay.Channels, onEvent: (PlayerEvent) -> Unit) {
    val current = overlay.currentChannelId
    val index = remember(overlay) { overlay.options.indexOfFirst { it.channelId == current } }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (index - 1).coerceAtLeast(0))
    val focus = remember { FocusRequester() }
    // The channel playing may not be in the list (another category): the focus lands on the first one then.
    val focused = overlay.options.getOrNull(index)?.channelId ?: overlay.options.firstOrNull()?.channelId
    LaunchedEffect(focused, list) {
        if (focused == null) return@LaunchedEffect
        // Wait until the lazy row is laid out before trying to focus it.
        snapshotFlow { list.layoutInfo.visibleItemsInfo.any { it.key == focused } }.first { it }
        focus.requestFocus()
    }
    Column(
        Modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .fillMaxHeight()
            .background(NpTheme.colors.surface1)
            .padding(start = NpDimens.SafeHorizontal, end = NpDimens.SpaceM)
            .padding(vertical = NpDimens.SafeVertical)
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceS),
    ) {
        Text(
            stringResource(R.string.player_channels),
            style = MaterialTheme.typography.headlineSmall,
            color = NpTheme.colors.textPrimary,
        )
        LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(NpDimens.SpaceXs)) {
            items(overlay.options, key = { it.channelId }, contentType = { "channel" }) { channel ->
                NpRadioRow(
                    label = channel.title,
                    selected = channel.channelId == current,
                    onSelect = { onEvent(PlayerEvent.SelectChannel(channel.channelId)) },
                    modifier = if (channel.channelId == focused) Modifier.focusRequester(focus) else Modifier,
                )
            }
        }
    }
}
