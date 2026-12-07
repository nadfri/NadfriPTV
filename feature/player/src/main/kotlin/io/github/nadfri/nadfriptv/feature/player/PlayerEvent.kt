package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResult
import io.github.nadfri.nadfriptv.core.model.AspectFormat
import io.github.nadfri.nadfriptv.core.model.SubtitleSize
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp

/** What the user (or an external player) does on the player screen. */
sealed interface PlayerEvent {
    /** A key was pressed: shows the controls, or keeps them up 5 s more. */
    data object KeyPressed : PlayerEvent

    /** Back: closes the open window, otherwise leaves the player. */
    data object Back : PlayerEvent

    /** The live preview of the Direct gallery, played by one player kept under the full screen. */
    sealed interface Gallery : PlayerEvent

    data class StartPreview(val channelId: Long) : Gallery

    data object ClosePreview : Gallery

    /** The preview goes full screen: in the player the user always uses, if there is one. */
    data object Expand : Gallery

    data object PreviewRestored : Gallery

    data object TogglePlay : PlayerEvent

    data class SeekBy(val deltaMs: Long) : PlayerEvent

    /** A 10-second jump from the bare picture, with a brief on-screen hint. */
    data class QuickSeek(val forward: Boolean) : PlayerEvent

    /** The cursor of the progress bar was let go at [positionMs]. */
    data class SeekTo(val positionMs: Long) : PlayerEvent

    /** Previous / next episode, or channel on live TV. */
    data class Skip(val step: Int) : PlayerEvent

    data object OpenChannels : PlayerEvent

    data class SelectChannel(val channelId: Long) : PlayerEvent

    /** A settings button of the controls: its choices open in a bubble above it. */
    data class OpenSettings(val section: SettingsSection) : PlayerEvent

    data class SelectAudio(val id: String) : PlayerEvent

    data class SelectSubtitles(val id: String?) : PlayerEvent

    data class SelectSpeed(val speed: Float) : PlayerEvent

    data class SelectQuality(val key: QualityKey) : PlayerEvent

    data class SelectAspect(val aspect: AspectFormat) : PlayerEvent

    data class SelectSubtitleSize(val size: SubtitleSize) : PlayerEvent

    /** « Lire avec… ». */
    data object OpenChooser : PlayerEvent

    /** A player from the chooser; null is the built-in one. [always] makes it the default. */
    data class ChoosePlayer(val app: ExternalPlayerApp?, val always: Boolean) : PlayerEvent

    data object ExternalLaunched : PlayerEvent

    data class ExternalReturned(val result: ExternalResult) : PlayerEvent

    data object ResumeHere : PlayerEvent

    data object ResumeFromStart : PlayerEvent

    data class AdjustResume(val deltaMs: Long) : PlayerEvent

    data object NextUpNow : PlayerEvent

    data object NextUpCancel : PlayerEvent

    data object Retry : PlayerEvent
}
