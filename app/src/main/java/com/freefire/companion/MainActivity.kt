package com.freefire.companion

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.graphics.Color
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var lesson: TextView
    private val white = Color.WHITE
    private val muted = Color.LTGRAY
    private val orange = Color.rgb(255, 125, 55)

    private val lessons = linkedMapOf(
        "HEADSHOT" to "HEADSHOT TRAINING\n\n1. Keep your crosshair around upper-chest level as you move.\n\n2. Practise a short, controlled upward drag in the training ground.\n\n3. Start close, then practise at medium range. Reset your aim between attempts.\n\n4. If shots pass over the target, make the drag smaller. Adjust gradually.",
        "SPEED" to "MOVEMENT & SPEED\n\n1. Learn your control layout so your thumbs do not need to search.\n\n2. Practise changing direction and using cover.\n\n3. Plan routes before crossing open spaces.\n\n4. Build consistency first; speed comes from clean decisions.",
        "ACCURACY" to "AIM ACCURACY\n\n1. Track smoothly before firing instead of making sudden corrections.\n\n2. Use controlled bursts when appropriate.\n\n3. Learn each weapon in the training ground.\n\n4. Adjust sensitivity in small steps and retest the same drill.",
        "AWARENESS" to "GAME AWARENESS\n\n1. Check surroundings regularly and listen for game audio cues.\n\n2. Use cover when rotating.\n\n3. Watch the safe zone and plan rotations early.\n\n4. After each match, choose one decision to improve."
    )

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra("resultCode", result.resultCode)
                putExtra("data", result.data)
            }
            startForegroundService(service)
            status.text = "Live capture started. Offline OCR coaching is active."
        } else status.text = "Screen sharing was not started."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(Color.rgb(16, 17, 20))
        }
        fun addText(value: String, size: Float, color: Int, bold: Boolean = false): TextView {
            val view = TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 9, 0, 9)
            }
            page.addView(view)
            return view
        }
        fun addButton(value: String, action: () -> Unit) {
            val button = Button(this).apply { text = value; setOnClickListener { action() } }
            page.addView(button, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        addText("FF  AI COMPANION", 27f, white, true)
        addText("LIVE GAMEPLAY COACH", 12f, orange, true)
        addText("Learn while you play.", 20f, white, true)
        addText("Screen sharing is user-controlled. Frames are analysed on-device; no gameplay inputs are automated.", 14f, muted)
        status = addText("Status: Screen sharing off", 14f, orange, true)
        addButton("START LIVE COACHING") {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            captureLauncher.launch(manager.createScreenCaptureIntent())
        }
        addButton("STOP COMPANION") {
            stopService(Intent(this, CaptureService::class.java))
            status.text = "Status: Screen sharing stopped"
        }
        addText("MATCH REVIEW", 19f, white, true)
        addText("Record your match results to receive a transparent practice score and next-step advice.", 14f, muted)
        addButton("OPEN MATCH REVIEW") { startActivity(Intent(this, MatchReviewActivity::class.java)) }

        addText("TRAINING ACADEMY", 19f, white, true)
        addButton("HEADSHOT CONTROL") { showLesson("HEADSHOT") }
        addButton("MOVEMENT & SPEED") { showLesson("SPEED") }
        addButton("AIM ACCURACY") { showLesson("ACCURACY") }
        addButton("GAME AWARENESS") { showLesson("AWARENESS") }
        lesson = addText(lessons["HEADSHOT"]!!, 15f, muted)
        addText("DAILY PRACTICE", 18f, white, true)
        addText("□ Crosshair placement\n□ Controlled drag-shot practice\n□ Tracking and recoil control\n□ Movement and cover drills\n□ Review one decision after a match", 14f, muted)
        addText("LIMITATIONS", 18f, white, true)
        addText("This build detects selected on-screen text and stores match notes. It does not reliably identify enemies, judge headshots from pixels, or understand the full 3D scene. Online AI vision needs a secure backend and is not connected. No game controls are automated.", 12f, Color.GRAY)
        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
    }

    private fun showLesson(key: String) { lesson.text = lessons[key] ?: "Lesson unavailable." }
}
