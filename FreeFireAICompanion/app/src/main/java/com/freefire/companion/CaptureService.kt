package com.freefire.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Base64
import android.util.DisplayMetrics
import android.view.WindowManager
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Consent-gated companion capture. Only sends occasional still frames to the
 * configured RK HTTPS endpoint while the user has explicitly started sharing.
 * It never reads game memory or interacts with game controls.
 */
class CaptureService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null
    private var endpoint: String = ""
    private var lastFrameAt = 0L
    private val sending = AtomicBoolean(false)
    private val network = Executors.newSingleThreadExecutor()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopCapture()
            stopSelf()
            return START_NOT_STICKY
        }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val permissionData = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_PERMISSION_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra<Intent>(EXTRA_PERMISSION_DATA)
        }
        endpoint = intent?.getStringExtra(EXTRA_ENDPOINT).orEmpty()
        if (resultCode == 0 || permissionData == null || !endpoint.startsWith("https://")) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val channelId = "rk_live_coach"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(
            channelId, "RK live coaching", NotificationManager.IMPORTANCE_LOW
        ))
        val notification: Notification = Notification.Builder(this, channelId)
            .setContentTitle("RK live coaching is active")
            .setContentText("Screen frames are shared with your RK server. Tap Stop in RK to end.")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        try {
            val managerProjection = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = managerProjection.getMediaProjection(resultCode, permissionData)
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val width = metrics.widthPixels.coerceAtLeast(1)
            val height = metrics.heightPixels.coerceAtLeast(1)
            val density = metrics.densityDpi

            captureThread = HandlerThread("rk-screen-capture").also { it.start() }
            captureHandler = Handler(captureThread!!.looper)
            imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            imageReader!!.setOnImageAvailableListener({ reader ->
                val now = System.currentTimeMillis()
                if (now - lastFrameAt >= FRAME_INTERVAL_MS && sending.compareAndSet(false, true)) {
                    lastFrameAt = now
                    val image = reader.acquireLatestImage()
                    if (image == null) {
                        sending.set(false)
                    } else {
                        try {
                            val plane = image.planes[0]
                            val buffer = plane.buffer
                            val pixelStride = plane.pixelStride
                            val rowStride = plane.rowStride
                            val rowPadding = rowStride - pixelStride * width
                            val padded = Bitmap.createBitmap(
                                width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888
                            )
                            padded.copyPixelsFromBuffer(buffer)
                            val frame = Bitmap.createBitmap(padded, 0, 0, width, height)
                            padded.recycle()
                            val scaledWidth = minOf(frame.width, 720)
                            val scaledHeight = (frame.height * (scaledWidth.toFloat() / frame.width)).toInt().coerceAtLeast(1)
                            val scaled = Bitmap.createScaledBitmap(frame, scaledWidth, scaledHeight, true)
                            frame.recycle()
                            val bytes = ByteArrayOutputStream().use { out ->
                                scaled.compress(Bitmap.CompressFormat.JPEG, 62, out)
                                out.toByteArray()
                            }
                            scaled.recycle()
                            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            network.execute { uploadFrame(encoded) }
                        } catch (_: Exception) {
                            sending.set(false)
                        } finally {
                            image.close()
                        }
                    }
                }
            }, captureHandler)

            projection!!.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopCapture()
                    stopSelf()
                }
            }, captureHandler)
            virtualDisplay = projection!!.createVirtualDisplay(
                "RK-FreeFireMAX-share", width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader!!.surface, null, captureHandler
            )
        } catch (_: Exception) {
            stopCapture()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    private fun uploadFrame(base64: String) {
        try {
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            val payload = JSONObject()
                .put("message", "Analyse this user-shared Free Fire MAX screen. Describe only what is clearly visible, then give one concise fair-play coaching suggestion. Do not infer hidden information.")
                .put("image", JSONObject().put("mimeType", "image/jpeg").put("data", base64))
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            connection.disconnect()
            if (code in 200..299) {
                val reply = JSONObject(response).optString("reply", "")
                if (reply.isNotBlank()) {
                    val update = Intent(ACTION_ANALYSIS).setPackage(packageName).putExtra(EXTRA_REPLY, reply)
                    sendBroadcast(update)
                }
            }
        } catch (_: Exception) {
            // Keep capture running; transient network failures are retried on the next frame.
        } finally {
            sending.set(false)
        }
    }

    private fun stopCapture() {
        try { virtualDisplay?.release() } catch (_: Exception) {}
        virtualDisplay = null
        try { imageReader?.setOnImageAvailableListener(null, null); imageReader?.close() } catch (_: Exception) {}
        imageReader = null
        val activeProjection = projection
        projection = null
        try { activeProjection?.stop() } catch (_: Exception) {}
        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE)
        else @Suppress("DEPRECATION") stopForeground(true)
    }

    override fun onDestroy() {
        stopCapture()
        network.shutdownNow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_PERMISSION_DATA = "data"
        const val EXTRA_ENDPOINT = "endpoint"
        const val ACTION_STOP = "com.freefire.companion.STOP_CAPTURE"
        const val ACTION_ANALYSIS = "com.freefire.companion.SCREEN_ANALYSIS"
        const val EXTRA_REPLY = "reply"
        private const val NOTIFICATION_ID = 10
        private const val FRAME_INTERVAL_MS = 6000L
    }
}
