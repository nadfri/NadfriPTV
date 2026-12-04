package io.github.nadfri.nadfriptv.core.domain.title

/** A provider date in the last [WINDOW_MS] can earn a « Nouveau » badge. */
object NewTitle {
    const val WINDOW_MS = 7L * 24 * 60 * 60 * 1000

    /** A date in the future (a provider's clock ahead of ours) counts as new; no date never does. */
    fun isNew(addedAt: Long?, now: Long): Boolean = addedAt != null && now - addedAt < WINDOW_MS
}
