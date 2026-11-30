package io.github.nadfri.nadfriptv.core.data.sync

import io.github.nadfri.nadfriptv.core.common.Clock
import io.github.nadfri.nadfriptv.core.database.TransactionRunner
import io.github.nadfri.nadfriptv.core.database.dao.ChannelDao
import io.github.nadfri.nadfriptv.core.database.dao.EpgDao
import io.github.nadfri.nadfriptv.core.database.entity.EpgProgramEntity
import io.github.nadfri.nadfriptv.core.datastore.CredentialStore
import io.github.nadfri.nadfriptv.core.model.PlaylistConnection
import io.github.nadfri.nadfriptv.core.network.xtream.XtreamClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Updates the TV guide, separately from the catalogue (SPEC-UX § 7: its own frequency, daily by
 * default). The guide is replaced as a whole, in one transaction: screens keep showing the old one
 * until the new one is complete. Only the playlist's channels and [KEEP_PAST_MS] … [KEEP_AHEAD_MS]
 * around now are kept, so a provider guide of several days for thousands of channels stays small.
 */
@Singleton
class GuideSyncer
    @Inject
    internal constructor(
        private val credentials: CredentialStore,
        private val channels: ChannelDao,
        private val epg: EpgDao,
        private val xtream: XtreamClient,
        private val transactions: TransactionRunner,
        private val clock: Clock,
    ) {
        private val lock = Mutex()

        /** Returns the number of programmes kept. M3U playlists have no guide yet (their `url-tvg` comes later). */
        suspend fun sync(playlistId: Long): Int =
            lock.withLock {
                val connection = credentials.get(playlistId) ?: throw MissingConnectionException()
                if (connection !is PlaylistConnection.Xtream) return@withLock 0
                val wanted = channels.epgChannelIds(playlistId).toHashSet()
                val now = clock.now()
                val from = now - KEEP_PAST_MS
                val to = now + KEEP_AHEAD_MS
                var kept = 0
                transactions.inTransaction {
                    epg.deleteForPlaylist(playlistId)
                    if (wanted.isEmpty()) return@inTransaction
                    xtream
                        .guide(connection) { channel, start, end -> end > from && start < to && channel in wanted }
                        .collect { batch ->
                            epg.insertAll(
                                batch.map {
                                    EpgProgramEntity(
                                        playlistId = playlistId,
                                        epgChannelId = it.epgChannelId,
                                        startAt = it.startAt,
                                        endAt = it.endAt,
                                        title = it.title,
                                        description = it.description,
                                    )
                                },
                            )
                            kept += batch.size
                        }
                }
                kept
            }

        internal companion object {
            const val KEEP_PAST_MS = 3 * 60 * 60 * 1000L
            const val KEEP_AHEAD_MS = 3 * 24 * 60 * 60 * 1000L
        }
    }
