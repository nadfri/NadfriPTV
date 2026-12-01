package io.github.nadfri.nadfriptv.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.nadfri.nadfriptv.core.model.PlayStart
import io.github.nadfri.nadfriptv.feature.player.PlayRequest
import io.github.nadfri.nadfriptv.feature.player.PlayerRoute as PlayerScreenRoute

/** The player, full screen over the screen that opened it (SheetOver); leaving it goes back there. */
internal fun EntryProviderScope<NavKey>.playerEntries(close: () -> Unit) {
    entry<PlayerRoute>(metadata = SheetOver.metadata) { route -> PlayerScreenRoute(route.request(), onExit = close) }
}

internal fun PlayerRoute.request(): PlayRequest =
    when (kind) {
        PlayKind.MOVIE -> PlayRequest.Movie(id, start)
        PlayKind.EPISODE -> PlayRequest.Episode(seriesId, id, start)
        PlayKind.CHANNEL -> PlayRequest.Channel(id)
    }

/** The « Reprendre » and « Depuis le début » buttons of the sheets and of Home. */
internal fun startOf(fromStart: Boolean) = if (fromStart) PlayStart.BEGINNING else PlayStart.RESUME

internal fun channelPlayer(channelId: Long) = PlayerRoute(PlayKind.CHANNEL, channelId)
