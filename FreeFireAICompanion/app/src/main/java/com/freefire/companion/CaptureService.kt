package com.freefire.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder

/**
 * Consent-gated screen-capture service.
 *
 * This service only holds the user's MediaProjection permission. It does not
 * capture, inspect, upload, or analyse screen contents; that functionality
 * must be implemented separately before describing live coaching as available.
 */
class CaptureService : Service() {
    private var projection: MediaProjection? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val permissionData = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_PERMISSION_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra<Intent>(EXTRA_PERMISSION_DATA)
        }

        // Never display a misleading "sharing active" notification without
        // the explicit system consent result supplied by the activity.
        if (resultCode == 0 || permissionData == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val channelId = "ff_companion_capture"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                channelId,
                "Screen sharing",
                NotificationManager.IMPORTANCE_LOW
            )
        )

        val notification: Notification = Notification.Builder(this, channelId)
            .setContentTitle("FF AI Companion")
            .setContentText("Screen sharing permission is active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        try {
            val projectionManager =
                getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = projectionManager.getMediaProjection(resultCode, permissionData)
            if (projection == null) {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        } catch (_: SecurityException) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        projection?.stop()
        projection = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_PERMISSION_DATA = "data"
        private const val NOTIFICATION_ID = 10
    }
}
