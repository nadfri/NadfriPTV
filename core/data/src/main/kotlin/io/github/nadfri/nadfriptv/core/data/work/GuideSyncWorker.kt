package io.github.nadfri.nadfriptv.core.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.nadfri.nadfriptv.core.data.sync.GuideSyncer
import io.github.nadfri.nadfriptv.core.data.sync.MissingConnectionException
import io.github.nadfri.nadfriptv.core.data.sync.SyncError
import java.io.IOException

/** Updates the TV guide in the background; network errors are retried later, up to 3 attempts. */
@HiltWorker
class GuideSyncWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val syncer: GuideSyncer,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val playlistId = inputData.getLong(SyncWorkData.KEY_PLAYLIST_ID, NO_PLAYLIST)
            return try {
                syncer.sync(playlistId)
                Result.success()
            } catch (e: IOException) {
                if (SyncError.of(e).isTransient && runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
            } catch (_: MissingConnectionException) {
                Result.failure()
            }
        }

        private companion object {
            const val NO_PLAYLIST = -1L
            const val MAX_ATTEMPTS = 3
        }
    }
