package io.github.nadfri.nadfriptv.core.player.external

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.nadfri.nadfriptv.core.player.R
import javax.inject.Inject

/**
 * Keeps NadfriPTV running while another player reads the relay: in the background, Android would
 * freeze the app after a few seconds and the video would stop.
 */
internal interface RelayKeepAlive {
    fun start()

    fun stop()
}

internal class ServiceKeepAlive
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : RelayKeepAlive {
        override fun start() {
            ContextCompat.startForegroundService(context, Intent(context, RelayService::class.java))
        }

        override fun stop() {
            context.stopService(Intent(context, RelayService::class.java))
        }
    }

/** A foreground service with nothing to do but exist while the relay serves a player. */
class RelayService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(),
            if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q
            ) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            },
        )
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat
                .Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(getString(R.string.relay_channel))
                .build(),
        )
        return NotificationCompat
            .Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(getString(R.string.relay_notification))
            .setOngoing(true)
            .build()
    }

    private companion object {
        const val CHANNEL = "relay"
        const val NOTIFICATION_ID = 7
    }
}
