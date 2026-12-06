package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.domain.playback.DefaultTracks
import io.github.nadfri.nadfriptv.core.domain.playback.NextUp
import io.github.nadfri.nadfriptv.core.model.PlayerDisplay
import io.github.nadfri.nadfriptv.core.player.PlayerError
import io.github.nadfri.nadfriptv.core.player.PlayerState
import io.github.nadfri.nadfriptv.core.player.PlayerStatus

/** What the view model decides; the rest of the screen state comes from the player. */
internal data class PlayerModel(
    val loading: Boolean = true,
    val request: PlayRequest? = null,
    val problem: PlayerProblem? = null,
    val playable: Playable? = null,
    val overlay: PlayerOverlay = PlayerOverlay.None,
    val nextUpCancelled: Boolean = false,
    val externalLaunch: ExternalLaunch? = null,
    val exit: Boolean = false,
    /** Where a seek is going, shown until the stream gets there. */
    val seekingTo: Long? = null,
    val seekHintForward: Boolean? = null,
)

/** What the player engine reports, gathered so the screen state is built in one place. */
internal data class EngineSnapshot(
    val state: PlayerState,
    val subtitles: String,
    val display: PlayerDisplay,
    val positionMs: Long,
)

internal fun playerUiState(model: PlayerModel, engine: EngineSnapshot, appLanguage: String): PlayerUiState {
    val playable = model.playable
    val state = engine.state
    // « Lire avec… » from the error message: the chooser takes its place, and Back brings it back.
    val choosing = model.overlay is PlayerOverlay.Chooser
    return PlayerUiState(
        loading = model.loading,
        problem =
            (model.problem ?: state.error?.takeIf { state.status == PlayerStatus.ERROR }?.toProblem())
                .takeUnless { choosing },
        problemCode =
            state.httpCode.takeIf {
                !choosing && model.problem == null && state.status == PlayerStatus.ERROR
            },
        title = playable?.title.orEmpty(),
        episode = playable?.episode,
        live = playable?.live == true,
        channelId = (model.request as? PlayRequest.Channel)?.channelId,
        playing = state.playing,
        buffering = state.status == PlayerStatus.BUFFERING,
        hasStarted = state.hasStarted,
        positionMs = shownPosition(model, engine.positionMs),
        durationMs = state.durationMs,
        hasPrevious = playable?.previous != null,
        hasNext = playable?.next != null,
        nextUp = nextUp(model, state, model.seekingTo ?: engine.positionMs),
        overlay = model.overlay,
        seekHintForward = model.seekHintForward,
        speed = state.speed,
        audio = audioOptions(state, appLanguage),
        subtitles = subtitleOptions(state, appLanguage),
        qualities = qualityOptions(playable, state),
        display = engine.display,
        videoWidth = state.videoWidth,
        videoHeight = state.videoHeight,
        subtitleText = engine.subtitles,
        externalLaunch = model.externalLaunch,
        exit = model.exit,
    )
}

/**
 * The position on the bar, read twice a second while playing. With the bar hidden (the bare picture)
 * it stays at 0: the screen state then does not change, and the screen is not composed again twice a
 * second for nothing during the whole film. A seek under way is always shown.
 */
private fun shownPosition(model: PlayerModel, positionMs: Long): Long {
    val barShown = model.overlay is PlayerOverlay.Controls || model.overlay is PlayerOverlay.Settings
    return model.seekingTo ?: if (barShown) positionMs else 0
}

/** Only over the bare picture or the controls, never over a window the user opened. */
private fun nextUp(model: PlayerModel, state: PlayerState, positionMs: Long): NextUpUi? {
    val shown =
        !model.nextUpCancelled && (model.overlay is PlayerOverlay.None || model.overlay is PlayerOverlay.Controls)
    val next = model.playable?.nextEpisode?.takeIf { shown }
    return next?.let { episode -> NextUp.secondsLeft(positionMs, state.durationMs)?.let { NextUpUi(episode, it) } }
}

private fun <T> appLanguageFirst(tracks: List<T>, language: (T) -> String?, appLanguage: String): List<T> {
    val app = DefaultTracks.languageCode(appLanguage)
    return tracks.sortedBy { if (DefaultTracks.languageCode(language(it)) == app) 0 else 1 }
}

private fun audioOptions(state: PlayerState, appLanguage: String): List<TrackOption> =
    appLanguageFirst(state.audioTracks, { it.language }, appLanguage).map {
        TrackOption(it.id, it.language, it.label, it.channelCount, selected = it.id == state.selectedAudioId)
    }

/** « Désactivés » comes last, after the app language and the other tracks (SPEC-UX § 5). */
private fun subtitleOptions(state: PlayerState, appLanguage: String): List<TrackOption> {
    if (state.subtitleTracks.isEmpty()) return emptyList()
    val tracks =
        appLanguageFirst(state.subtitleTracks, { it.language }, appLanguage).map {
            TrackOption(
                it.id,
                it.language,
                it.label,
                hearingImpaired = it.hearingImpaired,
                selected =
                    it.id == state.selectedSubtitleId,
            )
        }
    return tracks + TrackOption(null, null, null, selected = state.selectedSubtitleId == null)
}

/** Live channels offer their quality variants; other streams their video tracks, after « Auto ». */
private fun qualityOptions(playable: Playable?, state: PlayerState): List<QualityOption> =
    when {
        playable != null && playable.variants.size > 1 ->
            playable.variants
                .sortedByDescending { it.second?.ordinal ?: -1 }
                .map { (id, quality) ->
                    QualityOption(QualityKey.Variant(id), null, quality, selected = id == playable.contentId)
                }
        state.videoTracks.size < 2 -> emptyList()
        else ->
            listOf(QualityOption(QualityKey.Auto, null, null, selected = state.selectedVideoId == null)) +
                state.videoTracks.sortedByDescending { it.height }.map {
                    QualityOption(QualityKey.Track(it.id), it.height, null, selected = it.id == state.selectedVideoId)
                }
    }

private fun PlayerError.toProblem() =
    when (this) {
        PlayerError.NETWORK -> PlayerProblem.NETWORK
        PlayerError.REFUSED -> PlayerProblem.REFUSED
        PlayerError.UNSUPPORTED -> PlayerProblem.UNSUPPORTED
        PlayerError.OTHER -> PlayerProblem.OTHER
    }
