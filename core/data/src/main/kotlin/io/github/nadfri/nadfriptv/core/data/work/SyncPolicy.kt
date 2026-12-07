package io.github.nadfri.nadfriptv.core.data.work

import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.UpdateFrequency

/** Keeps the automatic updates in line with the frequency chosen in Settings (SPEC-UX § 7). */
interface CatalogSyncScheduler {
    fun schedule(playlist: Playlist, frequency: UpdateFrequency)

    /** Called once per launch: (re)schedules, and syncs now when the frequency asks for it. */
    fun onAppStart(playlist: Playlist, frequency: UpdateFrequency, now: Long)

    /** The TV guide has its own frequency (SPEC-UX § 7); « à chaque démarrage » refreshes it now. */
    fun onAppStartGuide(playlist: Playlist, frequency: UpdateFrequency)
}

/** Asks for a TV guide update, e.g. right after a catalogue sync brought new channels. */
fun interface GuideRefresher {
    fun refreshGuide(playlistId: Long)
}

/** Starts a sync the user did not ask for; its end is announced wherever the user is. */
fun interface AutomaticSyncStarter {
    fun startAutomatic(playlistId: Long, needsNetwork: Boolean)
}

/** When automatic updates happen (SPEC-UX § 7). */
object SyncPolicy {
    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private const val EVERY_3_DAYS = 3
    private const val WEEK_DAYS = 7

    fun periodDays(frequency: UpdateFrequency): Int? =
        when (frequency) {
            UpdateFrequency.DAILY -> 1
            UpdateFrequency.EVERY_3_DAYS -> EVERY_3_DAYS
            UpdateFrequency.WEEKLY -> WEEK_DAYS
            UpdateFrequency.ON_START, UpdateFrequency.MANUAL -> null
        }

    /**
     * « À chaque démarrage » syncs at every launch. A periodic frequency also syncs at launch when the
     * last update is overdue (the TV was off when it was due), so the catalogue never stays stale.
     */
    fun syncOnStart(frequency: UpdateFrequency, lastSyncAt: Long?, now: Long): Boolean {
        val days = periodDays(frequency)
        return when {
            frequency == UpdateFrequency.ON_START -> true
            days == null -> false
            lastSyncAt == null -> true
            else -> now - lastSyncAt >= days * DAY_MS
        }
    }
}
