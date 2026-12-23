package com.freefire.companion

import android.os.Bundle
import android.graphics.Color
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var answer: TextView
    private val tips = listOf(
        "Aim control" to "Keep your crosshair near upper-chest level, use small controlled adjustments, and practise slowly in Training Ground.",
        "Movement" to "Use cover before rotating. Avoid crossing open areas when a safer route is available, and pause briefly to check your surroundings.",
        "Survival" to "Choose fights carefully. Heal and reload in safe moments, keep track of the zone, and avoid chasing every opponent.",
        "Teamwork" to "Share enemy locations clearly, stay close enough to support teammates, and coordinate before pushing.",
        "Loadout" to "Choose weapons that suit the range you prefer. Practise recoil control with one weapon at a time rather than changing everything at once.",
        "Match review" to "After a match, identify one decision that worked and one you would change. Practise that single improvement in your next session.",
        "Fair play" to "Use the game's normal controls. Avoid cheats, modified clients, macros, and tools that automate aiming or firing."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(10, 18, 27))
        }
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value; textSize = size; setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 8, 0, 8)
            }
        page.addView(label("FF  AI COMPANION", 27f, Color.WHITE, true))
        page.addView(label("OFFLINE COACHING • ANDROID", 12f, Color.rgb(75, 225, 190), true))
        page.addView(label("Your practice hub", 22f, Color.WHITE, true))
        page.addView(label("Offline lessons and coaching tips are ready. Online AI chat is not connected until a secure backend is configured.", 14f, Color.LTGRAY))
        page.addView(label("COACHING LESSONS", 16f, Color.rgb(75, 225, 190), true))
        answer = label("Choose a lesson to get a practical tip.", 15f, Color.WHITE)
        answer.setBackgroundColor(Color.rgb(24, 39, 52))
        answer.setPadding(16, 16, 16, 16)
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tips.forEach { (title, body) ->
            val button = Button(this).apply {
                text = title
                setOnClickListener { answer.text = "$title\n\n$body" }
            }
            content.addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        content.addView(answer)
        content.addView(label("AI CHAT STATUS", 16f, Color.rgb(75, 225, 190), true))
        content.addView(label("Not configured — no AI server is connected. Offline lessons above work without internet. This app does not claim to analyse live gameplay.", 13f, Color.LTGRAY))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(page)
    }
}
