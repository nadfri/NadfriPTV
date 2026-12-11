package io.github.nadfri.nadfriptv.core.data.work

import android.content.Context
import android.os.SystemClock
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.nadfri.nadfriptv.core.data.sync.CatalogSyncer
import io.github.nadfri.nadfriptv.core.data.sync.MissingConnectionException
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import io.github.nadfri.nadfriptv.core.data.sync.SyncProgress
import io.github.nadfri.nadfriptv.core.model.ContentType
import java.io.IOException

/**
 * Runs one catalogue sync in the background, reporting progress as it goes. A sync started by the
 * user fails at once so the screen can explain why; a scheduled one retries later on network errors.
 * A successful sync then asks for a TV guide update, which runs as its own work. The periodic work
 * only starts a one-time sync ([SyncWorkData.KEY_TRIGGER]): the screens watch that one, so a scheduled
 * update shows its progress and its result like any other.
 */
@HiltWorker
class CatalogSyncWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val syncer: CatalogSyncer,
        private val guide: GuideRefresher,
        private val automatic: AutomaticSyncStarter,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val playlistId = inputData.getLong(SyncWorkData.KEY_PLAYLIST_ID, NO_PLAYLIST)
            if (inputData.getBoolean(SyncWorkData.KEY_TRIGGER, false)) {
                automatic.startAutomatic(playlistId, inputData.getBoolean(SyncWorkData.KEY_NEEDS_NETWORK, true))
                return Result.success()
            }
            var last = SyncProgress()
            val throttle =
                ProgressThrottle(PROGRESS_INTERVAL_MS, SystemClock::elapsedRealtime) {
                    setProgress(SyncWorkData.progress(it))
                }
            val only = SyncWorkData.readOnly(inputData)
            return try {
                val report =
                    syncer.sync(playlistId, only) { progress ->
                        last = progress
                        throttle.offer(progress)
                    }
                // New channels may have new guide ids: the guide follows each update of the channels.
                if (only == null || only == ContentType.LIVE) guide.refreshGuide(playlistId)
                if (only == null || only == ContentType.SERIES) syncer.checkFollowedSeries(playlistId)
                Result.success(SyncWorkData.progress(last, news = report.news))
            } catch (e: IOException) {
                failure(SyncError.of(e), last)
            } catch (e: MissingConnectionException) {
                failure(SyncError.of(e), last)
            }
        }

        private fun failure(error: SyncError, progress: SyncProgress): Result {
            val background = inputData.getBoolean(SyncWorkData.KEY_BACKGROUND, false)
            return if (background && error.isTransient && runAttemptCount < MAX_BACKGROUND_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure(SyncWorkData.progress(progress, error))
            }
        }

        private companion object {
            const val NO_PLAYLIST = -1L
            const val PROGRESS_INTERVAL_MS = 300L
            const val MAX_BACKGROUND_ATTEMPTS = 3
        }
    }
