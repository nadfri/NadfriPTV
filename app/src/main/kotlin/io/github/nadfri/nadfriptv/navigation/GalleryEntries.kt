package io.github.nadfri.nadfriptv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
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

/**
 * Where the player of the Direct gallery lives: in the Direct screen's own entry, so leaving Direct clears it
 * (and stops its stream). Its full screen, opened over Direct, borrows it from there.
 */
@Stable
internal class GalleryOwner {
    var owner by mutableStateOf<ViewModelStoreOwner?>(null)
}

internal fun EntryProviderScope<NavKey>.galleryEntries(backStack: NavBackStack<NavKey>, gallery: GalleryOwner) {
    entry<LiveRoute> {
        val owner = checkNotNull(LocalViewModelStoreOwner.current)
        DisposableEffect(owner) {
            gallery.owner = owner
            onDispose { if (gallery.owner === owner) gallery.owner = null }
        }
        LiveGallery(rememberGalleryPlayer(owner), visible = backStack.lastOrNull() == LiveRoute) { channelId ->
            backStack.add(LivePlayerRoute(channelId))
        }
    }
    entry<LivePlayerRoute>(metadata = SheetOver.metadata) { route ->
        // Direct is always under its full screen, built first; a restored stack waits one frame for it.
        val owner = gallery.owner ?: return@entry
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
