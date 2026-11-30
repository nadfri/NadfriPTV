package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.data.repository.PlayerRepository

/** Choices made in Réglages de lecture (SPEC-UX screen 10), remembered where the spec says so. */
internal object PlayerSettingsActions {
    suspend fun apply(
        event: PlayerEvent,
        session: PlaybackSession,
        repository: PlayerRepository,
        open: (PlayRequest) -> Unit,
    ) {
        when (event) {
            is PlayerEvent.SelectAudio -> session.selectAudio(event.id)
            is PlayerEvent.SelectSubtitles -> session.selectSubtitles(event.id)
            is PlayerEvent.SelectSpeed -> session.setSpeed(event.speed)
            is PlayerEvent.SelectAspect -> repository.setAspect(event.aspect)
            is PlayerEvent.SelectSubtitleSize -> repository.setSubtitleSize(event.size)
            is PlayerEvent.SelectQuality ->
                when (val key = event.key) {
                    QualityKey.Auto -> session.engine.selectVideo(null)
                    is QualityKey.Track -> session.engine.selectVideo(key.id)
                    is QualityKey.Variant -> open(PlayRequest.Channel(key.channelId))
                }
            else -> Unit
        }
    }
}
