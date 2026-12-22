package com.freefire.companion

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra("resultCode", result.resultCode)
                putExtra("data", result.data)
            }
            startForegroundService(service)
            status.text = "Screen sharing enabled. Analysis engine is not connected yet."
        } else status.text = "Screen sharing was not started."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            setBackgroundColor(Color.rgb(16,17,20))
        }
        fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = value; textSize = size; setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 10, 0, 10)
            }
        page.addView(text("FF  AI COMPANION", 27f, Color.WHITE, true))
        page.addView(text("YOUR BATTLE ROYALE COACH", 12f, Color.rgb(255,107,53), true))
        page.addView(text("Live screen companion", 21f, Color.WHITE, true))
        page.addView(text("Share your screen with this app to prepare for live gameplay guidance. Android will show a system permission prompt. You can stop sharing at any time from the notification.", 15f, Color.LTGRAY))
        status = text("Status: Not connected", 14f, Color.rgb(255,190,90))
        page.addView(status)
        val start = Button(this).apply {
            text = "START SCREEN SHARING"
            setOnClickListener {
                val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                captureLauncher.launch(manager.createScreenCaptureIntent())
            }
        }
        page.addView(start, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val stop = Button(this).apply {
            text = "STOP COMPANION"
            setOnClickListener { stopService(Intent(this@MainActivity, CaptureService::class.java)); status.text = "Status: Stopped" }
        }
        page.addView(stop, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        page.addView(text("COACHING MODULES", 17f, Color.WHITE, true))
        listOf("• Positioning and rotation tips", "• Survival decision coaching", "• Weapon/loadout suggestions", "• Post-match improvement notes").forEach { page.addView(text(it, 15f, Color.LTGRAY)) }
        page.addView(text("Prototype 0.1 — screen capture permission is implemented. Real-time game recognition and AI advice still need to be integrated.", 12f, Color.GRAY))
        setContentView(page)
    }
}
