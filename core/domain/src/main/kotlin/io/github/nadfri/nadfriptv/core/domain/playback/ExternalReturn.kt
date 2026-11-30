package io.github.nadfri.nadfriptv.core.domain.playback

/** What an external player said when it handed back (SPEC-UX § 6). */
sealed interface ExternalResult {
    /** VLC and MX Player give the position where the user stopped. */
    data class Reported(val positionMs: Long, val durationMs: Long?) : ExternalResult

    /** The player played to the end (MX Player then gives no position). */
    data object Completed : ExternalResult

    /** Any other player: nothing comes back, the position is estimated. */
    data object Unreported : ExternalResult

    /** Cancelled before playing, or the stream could not be played: nothing changes. */
    data object Failed : ExternalResult
}

/** Where the content stands once back from an external player. */
sealed interface ExternalResume {
    data class Exact(val positionMs: Long, val durationMs: Long?) : ExternalResume

    /** Start + time spent away, to be confirmed or adjusted by the user in the resume window. */
    data class Estimated(val positionMs: Long) : ExternalResume

    data object Watched : ExternalResume

    data object Unchanged : ExternalResume
}

object ExternalReturn {
    /**
     * [startMs] is where the external player was asked to start, [awayMs] the time spent outside
     * NadfriPTV and [durationMs] the duration known before leaving (null when unknown).
     */
    fun resolve(
        result: ExternalResult,
        startMs: Long,
        awayMs: Long,
        durationMs: Long?,
    ): ExternalResume =
        when (result) {
            is ExternalResult.Reported ->
                if (result.positionMs > 0) {
                    ExternalResume.Exact(result.positionMs, result.durationMs ?: durationMs)
                } else {
                    // VLC sends 0 when it never got its position: fall back to the estimate.
                    estimate(startMs, awayMs, durationMs)
                }
            ExternalResult.Completed -> ExternalResume.Watched
            ExternalResult.Unreported -> estimate(startMs, awayMs, durationMs)
            ExternalResult.Failed -> ExternalResume.Unchanged
        }

    private fun estimate(startMs: Long, awayMs: Long, durationMs: Long?): ExternalResume {
        val position = startMs + awayMs.coerceAtLeast(0)
        return if (durationMs != null && durationMs > 0 && position >= durationMs) {
            ExternalResume.Watched
        } else {
            ExternalResume.Estimated(position)
        }
    }
}
