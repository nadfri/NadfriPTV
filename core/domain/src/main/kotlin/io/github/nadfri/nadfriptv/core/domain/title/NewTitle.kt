package io.github.nadfri.nadfriptv.core.domain.title

/** A film the provider added in the last [WINDOW_MS] wears « Nouveau » on its poster. */
object NewTitle {
    const val WINDOW_MS = 7L * 24 * 60 * 60 * 1000

    /** A date in the future (a provider's clock ahead of ours) counts as new; no date never does. */
    fun isNew(addedAt: Long?, now: Long): Boolean = addedAt != null && now - addedAt < WINDOW_MS
}
