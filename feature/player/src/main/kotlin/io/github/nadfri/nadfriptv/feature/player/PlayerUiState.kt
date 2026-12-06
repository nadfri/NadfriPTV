package io.github.nadfri.nadfriptv.feature.player

import androidx.compose.runtime.Immutable
import io.github.nadfri.nadfriptv.core.model.PlayerDisplay
import io.github.nadfri.nadfriptv.core.model.Quality
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp

/** Lecteur (SPEC-UX screens 09 to 12): the picture, and what is drawn over it. */
@Immutable
data class PlayerUiState(
    val loading: Boolean = true,
    val problem: PlayerProblem? = null,
    /** HTTP status of a [PlayerProblem.REFUSED] stream. */
    val problemCode: Int? = null,
    val title: String = "",
    val episode: EpisodeLabel? = null,
    val live: Boolean = false,
    val channelId: Long? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val hasStarted: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val nextUp: NextUpUi? = null,
    val overlay: PlayerOverlay = PlayerOverlay.None,
    /** Direction of the transient seek hint, or null when it is hidden. */
    val seekHintForward: Boolean? = null,
    val speed: Float = 1f,
    val audio: List<TrackOption> = emptyList(),
    val subtitles: List<TrackOption> = emptyList(),
    val qualities: List<QualityOption> = emptyList(),
    val display: PlayerDisplay = PlayerDisplay(),
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val subtitleText: String = "",
    /** Set once: the screen opens this external player, then sends [PlayerEvent.ExternalLaunched]. */
    val externalLaunch: ExternalLaunch? = null,
    /** Set once: the screen leaves the player. */
    val exit: Boolean = false,
)

enum class PlayerProblem { NOT_FOUND, NO_CONNECTION, NETWORK, LIVE_TIMEOUT, REFUSED, UNSUPPORTED, OTHER }

@Immutable
data class EpisodeLabel(val season: Int, val number: Int, val title: String)

@Immutable
data class NextUpUi(val episode: EpisodeLabel, val secondsLeft: Int)

/** A channel in the merged category, with the stream to select. */
@Immutable
data class ChannelOption(val channelId: Long, val title: String)

/** One audio or subtitle choice; a null [id] is « Désactivés ». */
@Immutable
data class TrackOption(
    val id: String?,
    val language: String?,
    val label: String?,
    val channelCount: Int? = null,
    val hearingImpaired: Boolean = false,
    val selected: Boolean = false,
)

@Immutable
data class QualityOption(val key: QualityKey, val height: Int?, val quality: Quality?, val selected: Boolean)

sealed interface QualityKey {
    data object Auto : QualityKey

    data class Track(val id: String) : QualityKey

    /** Live channels: another quality variant of the same channel. */
    data class Variant(val channelId: Long) : QualityKey
}

/** At most one window over the picture at a time. */
sealed interface PlayerOverlay {
    data object None : PlayerOverlay

    data object Controls : PlayerOverlay

    @Immutable
    data class Channels(val options: List<ChannelOption>, val currentChannelId: Long) : PlayerOverlay

    /** Screen 10: the choices of one setting, in a bubble above its button; the controls stay. */
    data class Settings(val section: SettingsSection) : PlayerOverlay

    /** Screen 11. [estimated]: back from a player that gives no position, to adjust before saving. */
    @Immutable
    data class Resume(
        val positionMs: Long,
        val durationMs: Long,
        val secondsLeft: Int?,
        val estimated: Boolean = false,
    ) : PlayerOverlay

    /** Screen 12. */
    @Immutable
    /** [startMs] is where the chosen player opens, fixed when the chooser opens so it does not tick. */
    data class Chooser(
        val players: List<ExternalPlayerApp>,
        val defaultPackage: String?,
        val startMs: Long = 0,
    ) : PlayerOverlay

    /** An external player is open: the screen stays dark until it hands back. */
    data object Away : PlayerOverlay
}

enum class SettingsSection { AUDIO, SUBTITLES, SPEED, QUALITY, ASPECT }

@Immutable
data class ExternalLaunch(val app: ExternalPlayerApp, val url: String, val title: String, val startMs: Long)
