package io.github.nadfri.nadfriptv.core.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource

/** Track ids are « group:track » in the player's current track list. */
internal object TrackIds {
    fun of(groupIndex: Int, trackIndex: Int) = "$groupIndex:$trackIndex"

    fun parse(id: String): Pair<Int, Int>? {
        val parts = id.split(':')
        val group = parts.getOrNull(0)?.toIntOrNull()
        val track = parts.getOrNull(1)?.toIntOrNull()
        return if (parts.size == 2 && group != null && track != null) group to track else null
    }
}

/** Reads a [PlayerState] out of the Media3 player after each batch of events. */
@OptIn(UnstableApi::class)
internal object PlayerStates {
    fun of(player: Player, previous: PlayerState): PlayerState {
        val groups = player.currentTracks.groups
        val video = player.videoSize
        val error = player.playerError
        return PlayerState(
            status = status(player.playbackState, error),
            playing = player.isPlaying,
            hasStarted = previous.hasStarted || player.isPlayingAudioOnly(),
            durationMs = player.duration.takeIf { it != C.TIME_UNSET && !player.isCurrentMediaItemLive } ?: 0,
            live = player.isCurrentMediaItemLive,
            speed = player.playbackParameters.speed,
            audioTracks =
                tracks(
                    groups,
                    C.TRACK_TYPE_AUDIO,
                ) { id, f -> AudioTrack(id, f.language, f.label, f.channels()) },
            subtitleTracks =
                tracks(
                    groups,
                    C.TRACK_TYPE_TEXT,
                ) { id, f -> SubtitleTrack(id, f.language, f.label, f.sdh()) },
            videoTracks =
                tracks(groups, C.TRACK_TYPE_VIDEO) { id, f -> VideoTrack(id, f.width, f.height, f.bitrateOrNull()) }
                    .filter { it.height > 0 },
            selectedAudioId = selected(groups, C.TRACK_TYPE_AUDIO),
            selectedSubtitleId = selected(groups, C.TRACK_TYPE_TEXT),
            selectedVideoId = if (hasVideoOverride(player)) selected(groups, C.TRACK_TYPE_VIDEO) else null,
            videoWidth =
                if (video.width >
                    0
                ) {
                    (video.width * video.pixelWidthHeightRatio).toInt()
                } else {
                    previous.videoWidth
                },
            videoHeight = if (video.height > 0) video.height else previous.videoHeight,
            error = error?.let(::errorOf),
            httpCode = error?.let(::httpCodeOf),
        )
    }

    private fun Player.isPlayingAudioOnly(): Boolean =
        isPlaying &&
            currentTracks.isTypeSelected(C.TRACK_TYPE_AUDIO) &&
            !currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO)

    private fun status(state: Int, error: PlaybackException?) =
        when {
            error != null -> PlayerStatus.ERROR
            state == Player.STATE_BUFFERING -> PlayerStatus.BUFFERING
            state == Player.STATE_READY -> PlayerStatus.READY
            state == Player.STATE_ENDED -> PlayerStatus.ENDED
            else -> PlayerStatus.IDLE
        }

    private fun <T> tracks(groups: List<Tracks.Group>, type: Int, make: (String, Format) -> T): List<T> =
        groups.withIndex().filter { it.value.type == type }.flatMap { (groupIndex, group) ->
            (0 until group.length)
                .filter { group.isTrackSupported(it) }
                .map { make(TrackIds.of(groupIndex, it), group.getTrackFormat(it)) }
        }

    private fun selected(groups: List<Tracks.Group>, type: Int): String? =
        groups.withIndex().filter { it.value.type == type }.firstNotNullOfOrNull { (groupIndex, group) ->
            (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { TrackIds.of(groupIndex, it) }
        }

    private fun hasVideoOverride(player: Player) =
        player.trackSelectionParameters.overrides.keys
            .any { it.type == C.TRACK_TYPE_VIDEO }

    private fun Format.channels() = channelCount.takeIf { it != Format.NO_VALUE }

    private fun Format.bitrateOrNull() = bitrate.takeIf { it != Format.NO_VALUE }

    private fun Format.sdh() = roleFlags and C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND != 0

    /** The HTTP status of a refused stream, found in the causes of the player error. */
    @OptIn(UnstableApi::class)
    fun httpCodeOf(error: Throwable): Int? =
        generateSequence(error) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()
            ?.responseCode

    /** Media3 error codes: 2xxx input/output, 3xxx parsing, 4xxx decoding. */
    private fun errorOf(error: PlaybackException): PlayerError {
        val group = error.errorCode / ERROR_GROUP
        return when {
            httpCodeOf(error) != null -> PlayerError.REFUSED
            group == IO_ERRORS -> PlayerError.NETWORK
            group == PARSING_ERRORS || group == DECODING_ERRORS -> PlayerError.UNSUPPORTED
            else -> PlayerError.OTHER
        }
    }

    private const val ERROR_GROUP = 1_000
    private const val IO_ERRORS = 2
    private const val PARSING_ERRORS = 3
    private const val DECODING_ERRORS = 4
}
