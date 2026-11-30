package io.github.nadfri.nadfriptv.feature.player

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResult
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalResume
import io.github.nadfri.nadfriptv.core.domain.playback.ExternalReturn
import io.github.nadfri.nadfriptv.core.player.external.ExternalPlayerApp
import io.github.nadfri.nadfriptv.core.player.external.StreamRelay
import javax.inject.Inject

/**
 * Hands a content to an external player at a position and takes it back (SPEC-UX § 6): exact
 * positions are saved, estimated ones are offered for adjustment first. The player reads the stream
 * through [relay], so it gets it the way NadfriPTV does.
 */
internal class ExternalHandoff
    @Inject
    constructor(
        private val clock: Clock,
        private val relay: StreamRelay,
    ) {
        private var startMs = 0L
        private var leftAt = 0L
        private var durationMs = 0L

        suspend fun launch(
            app: ExternalPlayerApp,
            url: String,
            title: String,
            startMs: Long,
            durationMs: Long,
        ): ExternalLaunch {
            this.startMs = startMs
            this.durationMs = durationMs
            leftAt = clock.now()
            return ExternalLaunch(app, relay.open(url), title, startMs)
        }

        /** Saves what can be saved; returns the window to adjust an estimate, or null to leave the player. */
        suspend fun returned(result: ExternalResult, session: PlaybackSession): PlayerOverlay.Resume? {
            relay.close()
            val away = clock.now() - leftAt
            return when (val resume = ExternalReturn.resolve(result, startMs, away, durationMs.takeIf { it > 0 })) {
                is ExternalResume.Exact -> {
                    session.savePosition(resume.positionMs, resume.durationMs ?: durationMs)
                    null
                }
                is ExternalResume.Estimated ->
                    PlayerOverlay.Resume(
                        resume.positionMs,
                        durationMs,
                        null,
                        estimated = true,
                    )
                ExternalResume.Watched -> {
                    if (durationMs > 0) session.savePosition(durationMs, durationMs)
                    null
                }
                ExternalResume.Unchanged -> null
            }
        }

        /** The player screen is gone: stop serving the stream. */
        fun close() = relay.close()
    }
