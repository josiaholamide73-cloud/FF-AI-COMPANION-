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
        "HEADSHOT" to "HEADSHOT TRAINING\n\n1. Keep your crosshair around upper-chest level as you move; avoid staring at the floor.\n\n2. Practise a short, controlled upward drag while firing in the training ground. Use a comfortable speed rather than swiping wildly.\n\n3. Start at close range, then practise at medium range. Reset your aim between attempts.\n\n4. If shots pass over the target, make the drag smaller. If they stay low, adjust gradually.\n\n5. Practise in short sessions and focus on repeatable control, not luck.",
        "SPEED" to "MOVEMENT & SPEED\n\n1. Learn the layout of your movement and action controls so your thumbs do not need to search for them.\n\n2. Practise moving, changing direction and using cover in the training area.\n\n3. Plan your route before crossing open spaces. Use cover and avoid unnecessary movement.\n\n4. Keep control settings comfortable. A layout that causes missed taps will slow you down.\n\n5. Build consistency first; speed comes from clean decisions and practice.",
        "ACCURACY" to "AIM ACCURACY\n\n1. Track a target smoothly before firing instead of making sudden large corrections.\n\n2. Fire in controlled bursts when the weapon and distance call for it.\n\n3. Learn how each weapon behaves in the training ground.\n\n4. Adjust sensitivity in small steps, then test the same drill before changing it again.\n\n5. Review whether misses are caused by over-correction, recoil or poor distance choice.",
        "AWARENESS" to "GAME AWARENESS\n\n1. Check your surroundings regularly and listen for in-game audio cues.\n\n2. Use cover when rotating and avoid staying in one exposed position.\n\n3. Watch the safe zone and plan rotations early.\n\n4. Before engaging, consider cover, distance and whether you have a safe retreat.\n\n5. After each match, choose one decision to improve next round."
    )

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra("resultCode", result.resultCode)
                putExtra("data", result.data)
            }
            startForegroundService(service)
            status.text = "Live screen capture started. Offline text recognition and automatic voice tips are active."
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
            val button = Button(this).apply {
                text = value
                setOnClickListener { action() }
            }
            page.addView(button, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        addText("FF  AI COMPANION", 27f, white, true)
        addText("LIVE GAMEPLAY COACH", 12f, orange, true)
        addText("Learn while you play.", 20f, white, true)
        addText("Start screen sharing, approve Android's prompt, then switch to Free Fire. The coach reads selected screen text locally and speaks relevant reminders.", 14f, muted)
        status = addText("Status: Screen sharing off", 14f, orange, true)
        addButton("START LIVE COACHING") {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            captureLauncher.launch(manager.createScreenCaptureIntent())
        }
        addButton("STOP COMPANION") {
            stopService(Intent(this, CaptureService::class.java))
            status.text = "Status: Screen sharing stopped"
        }

        addText("TRAINING ACADEMY", 19f, white, true)
        addButton("HEADSHOT CONTROL") { showLesson("HEADSHOT") }
        addButton("MOVEMENT & SPEED") { showLesson("SPEED") }
        addButton("AIM ACCURACY") { showLesson("ACCURACY") }
        addButton("GAME AWARENESS") { showLesson("AWARENESS") }
        lesson = addText(lessons["HEADSHOT"]!!, 15f, muted)
        addText("DAILY PRACTICE CHECKLIST", 18f, white, true)
        addText("□ 5 minutes: crosshair placement\n□ 5 minutes: controlled drag-shot practice\n□ 5 minutes: tracking and recoil control\n□ 5 minutes: movement and cover drills\n□ Review one mistake after a match", 14f, muted)
        addText("Version 0.4 — offline screen-text recognition and automatic spoken reminders are included. Full scene understanding, opponent detection and cloud AI analysis are not included yet. No game controls are automated.", 12f, Color.GRAY)
        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
    }

    private fun showLesson(key: String) {
        lesson.text = lessons[key] ?: "Lesson unavailable."
    }
}
