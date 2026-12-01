package io.github.nadfri.nadfriptv.core.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

/** Builds the app's one ExoPlayer: small buffers, redirects allowed, audio focus handled. */
@OptIn(UnstableApi::class)
internal object ExoPlayerFactory {
    private const val USER_AGENT = "NadfriPTV"
    private const val TIMEOUT_MS = 10_000

    fun create(context: Context, listener: Player.Listener): ExoPlayer {
        val http =
            DefaultHttpDataSource
                .Factory()
                .setUserAgent(USER_AGENT)
                // Many IPTV servers redirect from http to https (or the reverse) to a load balancer.
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(TIMEOUT_MS)
                .setReadTimeoutMs(TIMEOUT_MS)
        return ExoPlayer
            .Builder(context, renderers(context))
            .setLoadControl(LoadControlConfig.create())
            .setMediaSourceFactory(DefaultMediaSourceFactory(http))
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { it.addListener(listener) }
    }

    /**
     * Speed (1.25×…) applied by the platform's audio output rather than Media3's Sonic time-stretch:
     * on the reference MediaTek box this halves the irregular video frames at 1.25×.
     */
    private fun renderers(context: Context): DefaultRenderersFactory =
        DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setEnableAudioOutputPlaybackParameters(true)
}

/** Track choices on a Media3 player, by the ids of [TrackIds]. */
internal object TrackSelector {
    /** Plays track [id] of [type]; unknown ids are ignored. */
    fun select(player: Player, type: Int, id: String) {
        val group =
            TrackIds.parse(id)?.let { (groupIndex, trackIndex) ->
                player.currentTracks.groups
                    .getOrNull(groupIndex)
                    ?.takeIf { it.type == type && trackIndex < it.length }
                    ?.let { TrackSelectionOverride(it.mediaTrackGroup, trackIndex) }
            } ?: return
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(type, false)
                .setOverrideForType(group)
                .build()
    }

    /** No track of [type] (subtitles off). */
    fun disable(player: Player, type: Int) {
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(type)
                .setTrackTypeDisabled(type, true)
                .build()
    }

    /** Lets the player pick ([C.TRACK_TYPE_VIDEO]: the quality follows the bandwidth). */
    fun automatic(player: Player, type: Int) {
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .clearOverridesOfType(type)
                .build()
    }

    /** Before a new stream: no override left from the previous one, subtitles off until chosen. */
    fun reset(player: Player) {
        player.trackSelectionParameters =
            player.trackSelectionParameters
                .buildUpon()
                .clearOverrides()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
    }
}
