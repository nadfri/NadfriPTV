package io.github.nadfri.nadfriptv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.feature.live.LiveVideoPreview
import io.github.nadfri.nadfriptv.feature.player.GalleryPlayerRoute
import io.github.nadfri.nadfriptv.feature.player.GalleryPreview
import io.github.nadfri.nadfriptv.feature.player.PlayerEvent
import io.github.nadfri.nadfriptv.feature.player.PlayerViewModel
import io.github.nadfri.nadfriptv.feature.player.rememberGalleryPlayer
import io.github.nadfri.nadfriptv.feature.live.LiveRoute as LiveScreenRoute

internal fun EntryProviderScope<NavKey>.galleryEntries(backStack: NavBackStack<NavKey>, owner: ViewModelStoreOwner) {
    entry<LiveRoute> {
        LiveGallery(rememberGalleryPlayer(owner), visible = backStack.lastOrNull() == LiveRoute) { channelId ->
            backStack.add(LivePlayerRoute(channelId))
        }
    }
    entry<LivePlayerRoute>(metadata = SheetOver.metadata) { route ->
        GalleryPlayerRoute(rememberGalleryPlayer(owner), route.channelId) {
            if (backStack.lastOrNull() == route) backStack.removeAt(backStack.lastIndex)
        }
    }
}

@Composable
private fun LiveGallery(player: PlayerViewModel, visible: Boolean, onFullscreen: (Long) -> Unit) {
    val state by player.uiState.collectAsStateWithLifecycle()
    DisposableEffect(player) {
        onDispose { player.onEvent(PlayerEvent.ClosePreview) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (visible) player.onEvent(PlayerEvent.ClosePreview)
    }
    val video =
        state.channelId?.takeIf { visible }?.let { id ->
            LiveVideoPreview(id, state.title, canExpand = state.problem == null) {
                GalleryPreview(player, state)
            }
        }
    LiveScreenRoute(
        onPlay = { id ->
            val latest = player.uiState.value
            if (latest.channelId == id && latest.problem == null) {
                onFullscreen(id)
            } else {
                player.onEvent(PlayerEvent.StartPreview(id))
            }
        },
        video = video,
        onLeaveCategory = { player.onEvent(PlayerEvent.ClosePreview) },
    )
}
