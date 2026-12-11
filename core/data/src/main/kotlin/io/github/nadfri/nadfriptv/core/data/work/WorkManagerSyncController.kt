package io.github.nadfri.nadfriptv.core.data.work

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import io.github.nadfri.nadfriptv.core.model.ContentType
import io.github.nadfri.nadfriptv.core.model.Playlist
import io.github.nadfri.nadfriptv.core.model.PlaylistKind
import io.github.nadfri.nadfriptv.core.model.UpdateFrequency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject

internal class WorkManagerSyncController
    @Inject
    constructor(private val workManager: WorkManager) :
    CatalogSyncController,
        CatalogSyncScheduler,
        GuideRefresher,
        AutomaticSyncStarter {
        override fun syncNow(playlist: Playlist, only: ContentType?) =
            enqueueSync(playlist.id, playlist.needsNetwork, automatic = false, only)

        /** Retries on network errors like any scheduled work, and is tagged so its end is announced. */
        override fun startAutomatic(playlistId: Long, needsNetwork: Boolean) =
            enqueueSync(playlistId, needsNetwork, automatic = true)

        private fun enqueueSync(
            playlistId: Long,
            needsNetwork: Boolean,
            automatic: Boolean,
            only: ContentType? = null,
        ) {
            val request =
                OneTimeWorkRequestBuilder<CatalogSyncWorker>()
                    .setInputData(SyncWorkData.input(playlistId, background = automatic, only))
                    .setConstraints(constraints(needsNetwork))
                    .apply { if (automatic) addTag(SyncWorkData.TAG_AUTOMATIC) }
                    .apply { only?.let { addTag(SyncWorkData.onlyTag(it)) } }
                    .build()
            workManager.enqueueUniqueWork(oneTimeName(playlistId), ExistingWorkPolicy.KEEP, request)
        }

        override fun status(playlistId: Long): Flow<SyncStatus> =
            workManager
                .getWorkInfosForUniqueWorkFlow(oneTimeName(playlistId))
                .map { infos -> SyncWorkData.status(infos.lastOrNull()) }
                .distinctUntilChanged()

        override fun schedule(playlist: Playlist, frequency: UpdateFrequency) {
            val days = SyncPolicy.periodDays(frequency)
            if (days == null) {
                workManager.cancelUniqueWork(periodicName(playlist.id))
                return
            }
            val request =
                PeriodicWorkRequestBuilder<CatalogSyncWorker>(days.toLong(), TimeUnit.DAYS)
                    .setInputData(SyncWorkData.trigger(playlist.id, playlist.needsNetwork))
                    .setInitialDelay(days.toLong(), TimeUnit.DAYS)
                    .build()
            workManager.enqueueUniquePeriodicWork(periodicName(playlist.id), ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        override fun onAppStart(playlist: Playlist, frequency: UpdateFrequency, now: Long) {
            schedule(playlist, frequency)
            if (SyncPolicy.syncOnStart(frequency, playlist.lastSyncAt, now)) {
                startAutomatic(playlist.id, playlist.needsNetwork)
            }
        }

        override fun refreshGuide(playlistId: Long) {
            val request =
                OneTimeWorkRequestBuilder<GuideSyncWorker>()
                    .setInputData(SyncWorkData.input(playlistId, background = true))
                    .setConstraints(networkRequired)
                    .build()
            workManager.enqueueUniqueWork(guideName(playlistId), ExistingWorkPolicy.REPLACE, request)
        }

        override fun onAppStartGuide(playlist: Playlist, frequency: UpdateFrequency) {
            val days = SyncPolicy.periodDays(frequency)
            if (days == null) {
                workManager.cancelUniqueWork(guidePeriodicName(playlist.id))
            } else {
                val request =
                    PeriodicWorkRequestBuilder<GuideSyncWorker>(days.toLong(), TimeUnit.DAYS)
                        .setInputData(SyncWorkData.input(playlist.id, background = true))
                        .setConstraints(networkRequired)
                        .setInitialDelay(days.toLong(), TimeUnit.DAYS)
                        .build()
                workManager.enqueueUniquePeriodicWork(
                    guidePeriodicName(playlist.id),
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request,
                )
            }
            if (frequency == UpdateFrequency.ON_START) refreshGuide(playlist.id)
        }

        private val networkRequired =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** A local file needs no network; a link or a server does. */
        private val Playlist.needsNetwork get() = kind != PlaylistKind.M3U_FILE

        private fun constraints(needsNetwork: Boolean) =
            Constraints
                .Builder()
                .setRequiredNetworkType(if (needsNetwork) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED)
                .build()
    }

private fun guideName(playlistId: Long) = "guide-sync-$playlistId"

private fun guidePeriodicName(playlistId: Long) = "guide-sync-periodic-$playlistId"

private fun oneTimeName(playlistId: Long) = "catalog-sync-$playlistId"

private fun periodicName(playlistId: Long) = "catalog-sync-periodic-$playlistId"
