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
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.util.DisplayMetrics
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.Locale
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import java.util.concurrent.Executors
import org.json.JSONObject

class CaptureService : Service(), TextToSpeech.OnInitListener {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var tts: TextToSpeech? = null
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private var ttsReady = false
    private var processingFrame = false
    private var lastTipAt = 0L
    private var lastTipKey = ""
    private var projectionCallback: MediaProjection.Callback? = null
    private var aiEndpoint: String = "https://ff-ai-companion-ks2m.vercel.app/api/chat"
    private var lastUploadAt = 0L
    private val uploadExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            val result = tts?.setLanguage(Locale.getDefault())
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
            speak("Free Fire coaching is active. I will give you practice tips when useful screen text is detected.")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channelId = "ff_companion_capture"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "Screen sharing and coaching", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification: Notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
                .setContentTitle("FF AI Companion")
                .setContentText("Screen analysis and automatic coaching are active")
                .setSmallIcon(android.R.drawable.ic_menu_view).build()
        } else {
            Notification.Builder(this)
                .setContentTitle("FF AI Companion")
                .setContentText("Screen analysis and automatic coaching are active")
                .setSmallIcon(android.R.drawable.ic_menu_view).build()
        }
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(10, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(10, notification)
        }

        aiEndpoint = intent?.getStringExtra("aiEndpoint")?.trim()
            ?.takeIf { it.startsWith("https://") && it.endsWith("/api/chat") }
            ?: "https://ff-ai-companion-ks2m.vercel.app/api/chat"
        setCaptureStatus("Permission received. Initialising screen capture…")
        val code = intent?.getIntExtra("resultCode", 0) ?: 0
        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            intent?.getParcelableExtra("data") as? Intent
        }
        if (data != null && projection == null) {
            val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            try {
                projection = mgr.getMediaProjection(code, data)
                startFrameCapture()
                if (virtualDisplay == null) throw IllegalStateException("Android did not create the screen capture display.")
                setCaptureStatus("Screen capture active. Waiting for the first frame…")
            } catch (error: Exception) {
                setCaptureStatus("Screen capture could not start: " + (error.message ?: "Android capture error"))
                stopCaptureResources()
                projection?.stop()
                projection = null
                stopSelf()
            }
        } else if (data == null) {
            setCaptureStatus("Android screen permission data was missing. Tap Start Live Screen Share again.")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startFrameCapture() {
        val mediaProjection = projection ?: return
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)

        // Limit capture resolution to reduce heat and battery use on entry-level phones.
        val scale = minOf(1f, 720f / metrics.widthPixels.toFloat())
        val width = (metrics.widthPixels * scale).toInt().coerceAtLeast(1)
        val height = (metrics.heightPixels * scale).toInt().coerceAtLeast(1)
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader?.setOnImageAvailableListener({ reader ->
            val image = try { reader.acquireLatestImage() } catch (_: Exception) { null }
            if (image != null) {
                if (!processingFrame) {
                    processingFrame = true
                    analyzeImage(image)
                } else {
                    image.close()
                }
            }
        }, null)

        projectionCallback = object : MediaProjection.Callback() {
            override fun onStop() {
                stopCaptureResources()
                stopSelf()
            }
        }
        mediaProjection.registerCallback(projectionCallback!!, null)
        virtualDisplay = mediaProjection.createVirtualDisplay(
            "FF-AI-Companion-Capture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            null
        )
    }

    private fun analyzeImage(image: Image) {
        val bitmap = try {
            imageToBitmap(image)
        } catch (_: Exception) {
            null
        } finally {
            image.close()
        }
        if (bitmap == null) {
            processingFrame = false
            return
        }

        getSharedPreferences("live_coach", MODE_PRIVATE).edit()
            .putLong("latest_frame_at", System.currentTimeMillis())
            .putString("capture_status", "Screen capture active · frames received")
            .apply()
        uploadFrameIfDue(bitmap)
        val input = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(input)
            .addOnSuccessListener { result ->
                coachFromRecognizedText(result.text.lowercase(Locale.ROOT))
            }
            .addOnFailureListener {
                // A missed OCR frame is non-fatal; the next frame will be analysed.
            }
            .addOnCompleteListener {
                bitmap.recycle()
                processingFrame = false
            }
    }


    // Send a compressed still frame to the user's secure RK backend at most once every 5 seconds.
    private fun uploadFrameIfDue(bitmap: Bitmap) {
        val endpoint = aiEndpoint
        val now = System.currentTimeMillis()
        if (endpoint.isBlank() || now - lastUploadAt < 5000L) return
        lastUploadAt = now
        val output = ByteArrayOutputStream()
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 58, output)) {
            setUploadStatus("Could not compress the screen frame.")
            return
        }
        val encoded = Base64.getEncoder().encodeToString(output.toByteArray())
        setUploadStatus("Sending a screen frame to RK…")
        uploadExecutor.execute {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 20000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val body = JSONObject().apply {
                    put("message", "Analyse this live shared screen. Briefly describe what is visible and give one helpful fair-play Free Fire coaching tip.")
                    put("image", JSONObject().apply { put("mimeType", "image/jpeg"); put("data", encoded) })
                }.toString()
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code in 200..299) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val reply = JSONObject(response).optString("reply")
                    val message = if (reply.isNotBlank()) reply.take(1800) else "RK received the screen frame but returned an empty analysis."
                    getSharedPreferences("live_coach", MODE_PRIVATE).edit()
                        .putString("latest_ai_analysis", message)
                        .putLong("latest_ai_analysis_at", System.currentTimeMillis())
                        .putString("upload_status", "RK analysed the latest screen frame successfully.")
                        .apply()
                } else {
                    val details = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    getSharedPreferences("live_coach", MODE_PRIVATE).edit()
                        .putString("latest_ai_analysis", "RK server returned HTTP " + code + ". " + details.take(350))
                        .putLong("latest_ai_analysis_at", System.currentTimeMillis())
                        .putString("upload_status", "Server error HTTP " + code + ".")
                        .apply()
                }
            } catch (error: Exception) {
                getSharedPreferences("live_coach", MODE_PRIVATE).edit()
                    .putString("latest_ai_analysis", "RK could not reach the server: " + (error.message ?: "network error") + ". Check the saved HTTPS URL and internet connection.")
                    .putLong("latest_ai_analysis_at", System.currentTimeMillis())
                    .putString("upload_status", "Network error: " + (error.message ?: "unknown"))
                    .apply()
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun setCaptureStatus(message: String) {
        getSharedPreferences("live_coach", MODE_PRIVATE).edit()
            .putString("capture_status", message)
            .apply()
    }

    private fun setUploadStatus(message: String) {
        getSharedPreferences("live_coach", MODE_PRIVATE).edit()
            .putString("upload_status", message)
            .apply()
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        buffer.rewind()
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val paddedWidth = rowStride / pixelStride
        val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(buffer)
        return if (paddedWidth == image.width) padded else {
            val cropped = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
            padded.recycle()
            cropped
        }
    }

    private fun coachFromRecognizedText(text: String) {
        val now = System.currentTimeMillis()
        // Keep a short local OCR sample for diagnostics; a compressed frame is also uploaded when an AI endpoint is configured.
        getSharedPreferences("live_coach", MODE_PRIVATE).edit()
            .putString("latest_ocr", text.take(1200))
            .putLong("latest_ocr_at", now)
            .apply()
        val tip = when {
            text.contains("safe zone") || text.contains("zone is shrinking") ||
                text.contains("play zone") || text.contains("danger zone") ->
                "Zone reminder: plan your rotation early and move using cover. Avoid crossing open ground."
            text.contains("revive") || text.contains("help up") ->
                "Before helping a teammate, check nearby cover and make sure the area is reasonably safe."
            text.contains("airdrop") || text.contains("supply drop") ->
                "Airdrop reminder: check your surroundings before approaching. Do not rush into an exposed area."
            text.contains("booyah") ->
                "Well played. Think about which decisions helped you survive so you can repeat them."
            else -> null
        }

        if (tip != null && (tip != lastTipKey || now - lastTipAt > 25000L)) {
            lastTipKey = tip
            lastTipAt = now
            speak(tip)
        }
    }

    private fun speak(message: String) {
        if (ttsReady) {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "ff_coach_${System.currentTimeMillis()}")
        }
    }

    private fun stopCaptureResources() {
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.setOnImageAvailableListener(null, null)
        imageReader?.close()
        imageReader = null
        projectionCallback?.let { callback -> projection?.unregisterCallback(callback) }
        projectionCallback = null
    }

    override fun onDestroy() {
        setCaptureStatus("Screen sharing stopped.")
        stopCaptureResources()
        projection?.stop()
        projection = null
        recognizer.close()
        uploadExecutor.shutdownNow()
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
