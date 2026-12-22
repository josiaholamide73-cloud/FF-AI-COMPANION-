package com.freefire.companion

import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MatchReviewActivity : AppCompatActivity() {
    private lateinit var kills: EditText
    private lateinit var damage: EditText
    private lateinit var placement: EditText
    private lateinit var survival: EditText
    private lateinit var result: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.rgb(16, 17, 20))
        }
        fun heading(text: String, size: Float = 18f): TextView {
            return TextView(this).apply {
                this.text = text
                textSize = size
                setTextColor(Color.WHITE)
                setPadding(0, 12, 0, 8)
            }.also { page.addView(it) }
        }
        fun field(label: String, hint: String): EditText {
            heading(label, 14f)
            return EditText(this).apply {
                this.hint = hint
                setHintTextColor(Color.LTGRAY)
                setTextColor(Color.WHITE)
                setSingleLine(true)
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setPadding(12, 8, 12, 8)
                setBackgroundColor(Color.rgb(40, 42, 48))
            }.also { page.addView(it, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)) }
        }
        heading("MATCH PERFORMANCE REVIEW", 23f)
        heading("Enter the results shown by your game. This review is based on your entries, not hidden game telemetry.", 14f)
        kills = field("ELIMINATIONS", "e.g. 4")
        damage = field("DAMAGE", "e.g. 1250")
        placement = field("FINAL PLACEMENT", "e.g. 3")
        survival = field("SURVIVAL TIME (MINUTES)", "e.g. 12")
        val save = Button(this).apply {
            text = "SAVE & REVIEW MATCH"
            setOnClickListener { review() }
        }
        page.addView(save)
        result = heading("Your feedback will appear here.", 15f)
        heading("SCORING", 18f)
        heading("The 0–100 practice score rewards eliminations, damage, survival and placement using simple fixed ranges. It is a training indicator, not an official Free Fire rank or an objective skill measurement.", 13f)
        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
        loadPrevious()
    }

    private fun number(field: EditText): Int? {
        val raw = field.text.toString().trim()
        if (raw.isEmpty()) return null
        return raw.toIntOrNull()?.takeIf { it >= 0 }
    }

    private fun review() {
        val k = number(kills)
        val d = number(damage)
        val p = number(placement)
        val s = number(survival)
        if (k == null || d == null || p == null || s == null || p < 1) {
            result.text = "Enter valid non-negative whole numbers. Placement must be at least 1."
            return
        }
        val eliminationPoints = (k * 8).coerceAtMost(24)
        val damagePoints = (d / 50).coerceAtMost(25)
        val survivalPoints = (s * 2).coerceAtMost(20)
        val placementPoints = when (p) { 1 -> 31; 2 -> 25; 3 -> 20; in 4..5 -> 15; in 6..10 -> 10; else -> 5 }
        val score = (eliminationPoints + damagePoints + survivalPoints + placementPoints).coerceIn(0, 100)
        val tips = mutableListOf<String>()
        if (k < 2) tips.add("Practise tracking and controlled bursts in the training ground.")
        if (d < 500) tips.add("Work on choosing comfortable engagement distances and keeping your crosshair ready.")
        if (s < 8) tips.add("Review rotations and use cover before crossing open areas.")
        if (p > 5) tips.add("Plan safe-zone rotations earlier and avoid unnecessary fights.")
        if (tips.isEmpty()) tips.add("Choose one moment from this match to review and repeat the decisions that worked.")
        val feedback = "PRACTICE SCORE: $score/100\n\nBreakdown: eliminations $eliminationPoints/24 • damage $damagePoints/25 • survival $survivalPoints/20 • placement $placementPoints/31\n\nNEXT PRACTICE TARGET\n" + tips.joinToString("\n")
        result.text = feedback
        getSharedPreferences("match_review", MODE_PRIVATE).edit()
            .putInt("kills", k).putInt("damage", d).putInt("placement", p)
            .putInt("survival", s).putInt("score", score).putString("feedback", feedback).apply()
    }

    private fun loadPrevious() {
        val prefs = getSharedPreferences("match_review", MODE_PRIVATE)
        if (prefs.contains("score")) {
            kills.setText(prefs.getInt("kills", 0).toString())
            damage.setText(prefs.getInt("damage", 0).toString())
            placement.setText(prefs.getInt("placement", 1).toString())
            survival.setText(prefs.getInt("survival", 0).toString())
            result.text = "LAST SAVED REVIEW\n\n" + (prefs.getString("feedback", "") ?: "")
        }
    }
}
