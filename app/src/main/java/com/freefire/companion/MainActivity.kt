package com.freefire.companion

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var lesson: TextView
    private lateinit var screenAnalysis: TextView
    private val uiHandler = Handler(Looper.getMainLooper())
    private val refreshScreenAnalysis = object : Runnable {
        override fun run() {
            if (::screenAnalysis.isInitialized) {
                val prefs = getSharedPreferences("live_coach", MODE_PRIVATE)
                val capture = prefs.getString("capture_status", "Screen sharing is off. Tap Start Live Screen Share.")
                    .orEmpty()
                val upload = prefs.getString("upload_status", "").orEmpty()
                val latest = prefs.getString("latest_ai_analysis", "").orEmpty()
                screenAnalysis.text = buildString {
                    append(capture)
                    if (upload.isNotBlank()) append("\n\nConnection: ").append(upload)
                    if (latest.isNotBlank()) append("\n\nLATEST ANALYSIS\n").append(latest)
                }
            }
            uiHandler.postDelayed(this, 1500L)
        }
    }
    private val bg = Color.rgb(11, 14, 20)
    private val panel = Color.rgb(23, 29, 40)
    private val white = Color.rgb(245, 247, 250)
    private val muted = Color.rgb(164, 175, 192)
    private val orange = Color.rgb(255, 112, 55)
    private val cyan = Color.rgb(47, 205, 214)

    private val lessons = linkedMapOf(
        "HEADSHOT" to "Keep your crosshair around upper-chest level as you move. Practise a short, controlled upward drag in the training ground. Start close, then practise at medium range. If shots pass over the target, make the drag smaller and adjust gradually.",
        "SPEED" to "Learn your control layout so your thumbs do not need to search. Practise changing direction and using cover. Plan routes before crossing open spaces. Build consistency first; speed comes from clean decisions.",
        "ACCURACY" to "Track smoothly before firing instead of making sudden corrections. Use controlled bursts when appropriate. Learn each weapon in the training ground. Adjust sensitivity in small steps and retest the same drill.",
        "AWARENESS" to "Check surroundings regularly and listen for game audio cues. Use cover when rotating. Watch the safe zone and plan rotations early. After each match, choose one decision to improve."
    )

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra("resultCode", result.resultCode)
                putExtra("aiEndpoint", getSharedPreferences("rk_settings", MODE_PRIVATE).getString("ai_endpoint", "https://ff-ai-companion-ks2m.vercel.app/api/chat").orEmpty())
                putExtra("data", result.data)
            }
            try {
                getSharedPreferences("live_coach", MODE_PRIVATE).edit()
                    .putString("capture_status", "Android permission granted. Starting capture…")
                    .putString("upload_status", "Waiting for the first frame upload…")
                    .remove("latest_ai_analysis")
                    .apply()
                startForegroundService(service)
                status.text = "● PERMISSION GRANTED · STARTING SCREEN CAPTURE…"
                status.setTextColor(cyan)
            } catch (error: Exception) {
                status.text = "● COACHING COULD NOT START: " + (error.message ?: "please try again")
                status.setTextColor(orange)
            }
        } else {
            status.text = "● SCREEN SHARING NOT STARTED"
            status.setTextColor(orange)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            status.text = "● NOTIFICATION ACCESS DENIED — STARTING WITH LIMITED STATUS VISIBILITY"
            status.setTextColor(orange)
        }
        launchScreenCapture()
    }

    private fun startCoaching() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            launchScreenCapture()
        }
    }

    private fun launchScreenCapture() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    override fun onResume() {
        super.onResume()
        uiHandler.removeCallbacks(refreshScreenAnalysis)
        uiHandler.post(refreshScreenAnalysis)
    }

    override fun onPause() {
        uiHandler.removeCallbacks(refreshScreenAnalysis)
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(30))
            setBackgroundColor(bg)
        }
        fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setLineSpacing(dp(3).toFloat(), 1f)
            }
        fun addCard(content: LinearLayout, accent: Int = Color.TRANSPARENT) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(17), dp(16), dp(17), dp(16))
                background = rounded(panel, 20, if (accent == Color.TRANSPARENT) Color.rgb(43, 53, 69) else accent, 1)
                addView(content)
            }
            page.addView(card, matchWrap())
            page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(12)))
        }
        fun cardColumn(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addButton(label: String, color: Int, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                textSize = 14f
                isAllCaps = false
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                background = rounded(color, 14)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener { action() }
            }
            page.addView(button, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
            page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(9)))
        }
        fun section(label: String) {
            val heading = text(label, 12f, cyan, true).apply { letterSpacing = 0.12f }
            page.addView(heading)
            page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(9)))
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "FF"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = android.view.Gravity.CENTER
            background = rounded(orange, 14)
        }
        brand.addView(logo, LinearLayout.LayoutParams(dp(54), dp(54)))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
            addView(text("AI COMPANION", 20f, white, true))
            addView(text("FREE FIRE TRAINING SYSTEM", 10f, muted, true))
        }
        brand.addView(brandText)
        page.addView(brand)
        page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(22)))

        val hero = cardColumn()
        hero.addView(text("PLAY SMARTER.", 27f, white, true))
        hero.addView(text("TRAIN BETTER.", 27f, orange, true))
        hero.addView(text("Your personal gameplay learning companion.", 14f, muted).apply { setPadding(0, dp(8), 0, dp(14)) })
        hero.addView(text("LIVE COACHING", 11f, cyan, true))
        status = text("● SCREEN SHARING OFF", 13f, orange, true).apply { setPadding(0, dp(5), 0, dp(12)) }
        hero.addView(status)
        addCard(hero, orange)


        section("RK AI SERVER")
        val endpointLabel = text("Paste your deployed RK backend URL ending in /api/chat. Keep your Gemini API key only in Vercel.", 12f, muted)
        page.addView(endpointLabel, matchWrap())
        val endpointInput = EditText(this).apply {
            setSingleLine(true)
            textSize = 13f
            setTextColor(white)
            setHintTextColor(muted)
            hint = "https://your-project.vercel.app/api/chat"
            setText(getSharedPreferences("rk_settings", MODE_PRIVATE).getString("ai_endpoint", "https://ff-ai-companion-ks2m.vercel.app/api/chat"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(Color.rgb(23, 29, 40), 12, Color.rgb(43, 53, 69), 1)
        }
        page.addView(endpointInput, matchWrap())
        addButton("SAVE RK SERVER URL", Color.rgb(35, 112, 126)) {
            val value = endpointInput.text.toString().trim()
            if (value.startsWith("https://") && value.endsWith("/api/chat")) {
                getSharedPreferences("rk_settings", MODE_PRIVATE).edit().putString("ai_endpoint", value).apply()
                status.text = "● RK SERVER URL SAVED"
                status.setTextColor(cyan)
            } else {
                status.text = "● ENTER A VALID HTTPS URL ENDING /api/chat"
                status.setTextColor(orange)
            }
        }

        section("LIVE SCREEN SHARE")
        val liveScreen = cardColumn()
        liveScreen.addView(text("SHOW RK YOUR SCREEN", 17f, white, true))
        liveScreen.addView(text("Share your screen with Android's permission prompt. RK analyses a compressed still frame about every five seconds while sharing is active.", 13f, muted).apply {
            setPadding(0, dp(6), 0, dp(12))
        })
        screenAnalysis = text("Waiting for RK's first screen analysis. Start sharing and keep the RK server URL saved.", 14f, white).apply {
            setPadding(dp(13), dp(13), dp(13), dp(13))
            background = rounded(Color.rgb(12, 35, 39), 14, Color.rgb(35, 112, 126), 1)
        }
        liveScreen.addView(text("LATEST RK ANALYSIS", 11f, cyan, true))
        liveScreen.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(7)))
        liveScreen.addView(screenAnalysis, matchWrap())
        addCard(liveScreen, cyan)
        addButton("▶   START LIVE SCREEN SHARE", orange) {
            startCoaching()
        }
        addButton("■   STOP SCREEN SHARE", Color.rgb(53, 65, 82)) {
            stopService(Intent(this, CaptureService::class.java))
            getSharedPreferences("live_coach", MODE_PRIVATE).edit()
                .putString("capture_status", "Screen sharing stopped.")
                .apply()
            status.text = "● SCREEN SHARING STOPPED"
            status.setTextColor(orange)
        }

        section("YOUR TRAINING HUB")
        val review = cardColumn()
        review.addView(text("MATCH REVIEW", 17f, white, true))
        review.addView(text("Turn your match results into practical next steps.", 13f, muted).apply { setPadding(0, dp(5), 0, dp(12)) })
        val reviewButton = Button(this).apply {
            text = "OPEN MATCH REVIEW  →"
            isAllCaps = false
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(Color.rgb(35, 112, 126), 12)
            setOnClickListener { startActivity(Intent(this@MainActivity, MatchReviewActivity::class.java)) }
        }
        review.addView(reviewButton, matchWrap())
        addCard(review, cyan)

        section("SKILL ACADEMY")
        val academy = cardColumn()
        val options = listOf("HEADSHOT CONTROL" to "HEADSHOT", "MOVEMENT & SPEED" to "SPEED", "AIM ACCURACY" to "ACCURACY", "GAME AWARENESS" to "AWARENESS")
        options.forEach { (label, key) ->
            val b = Button(this).apply {
                text = label + "   ›"
                isAllCaps = false
                gravity = android.view.Gravity.CENTER_VERTICAL
                setTextColor(white)
                background = rounded(Color.rgb(34, 42, 56), 12)
                setOnClickListener {
                    lesson.text = lessons[key] ?: ""
                    lessonTitle.text = label
                }
            }
            academy.addView(b, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
            academy.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(7)))
        }
        lessonTitle = text("HEADSHOT CONTROL", 15f, orange, true)
        academy.addView(lessonTitle)
        lesson = text(lessons["HEADSHOT"] ?: "", 13f, muted).apply { setPadding(0, dp(7), 0, 0) }
        academy.addView(lesson)
        addCard(academy)
        addButton("OPEN COMPLETE SKILL ACADEMY  →", Color.rgb(35, 112, 126)) {
            startActivity(Intent(this, AcademyActivity::class.java))
        }

        section("DAILY PRACTICE")
        val routine = cardColumn()
        routine.addView(text("01   Crosshair placement", 14f, white))
        routine.addView(text("02   Controlled drag-shot practice", 14f, white))
        routine.addView(text("03   Tracking and recoil control", 14f, white))
        routine.addView(text("04   Movement and cover drills", 14f, white))
        routine.addView(text("05   Review one decision after a match", 14f, white))
        addCard(routine)

        section("TRANSPARENCY")
        val note = cardColumn()
        note.addView(text("Screen sharing starts only after you approve Android's permission prompt. While sharing is active and an HTTPS RK server URL is saved, compressed screen frames are sent about every five seconds for AI analysis. The app displays RK's latest returned analysis here. Local OCR tips can continue offline. No gameplay inputs are automated.", 12f, muted))
        addCard(note)

        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        scroll.addView(page)
        setContentView(scroll)
    }

    private lateinit var lessonTitle: TextView
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT, strokeWidth: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeWidth > 0) setStroke(dp(strokeWidth), stroke)
        }
}
