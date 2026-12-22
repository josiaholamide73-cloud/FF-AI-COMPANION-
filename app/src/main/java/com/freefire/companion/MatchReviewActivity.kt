package com.freefire.companion

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
    private val bg = Color.rgb(11, 14, 20)
    private val panel = Color.rgb(23, 29, 40)
    private val white = Color.rgb(245, 247, 250)
    private val muted = Color.rgb(164, 175, 192)
    private val cyan = Color.rgb(47, 205, 214)
    private val orange = Color.rgb(255, 112, 55)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(30))
            setBackgroundColor(bg)
        }
        fun heading(value: String, size: Float, color: Int = white, bold: Boolean = false): TextView =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setLineSpacing(dp(3).toFloat(), 1f)
            }
        fun card(child: android.view.View) {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(17), dp(16), dp(17), dp(16))
                background = rounded(panel, 18)
                addView(child)
            }
            page.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(12)))
        }
        page.addView(heading("MATCH REVIEW", 26f, white, true))
        page.addView(heading("YOUR PERFORMANCE. YOUR NEXT LEVEL.", 11f, cyan, true))
        page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(14)))
        card(heading("Enter the results shown in your game. Your review is based on your entries, not hidden game telemetry.", 14f, muted))
        kills = field(page, "ELIMINATIONS", "e.g. 4")
        damage = field(page, "DAMAGE", "e.g. 1250")
        placement = field(page, "FINAL PLACEMENT", "e.g. 3")
        survival = field(page, "SURVIVAL TIME (MINUTES)", "e.g. 12")
        val save = Button(this).apply {
            text = "SAVE & REVIEW MATCH"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = rounded(orange, 14)
            setOnClickListener { review() }
        }
        page.addView(save, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)))
        page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(14)))
        result = heading("Your feedback will appear here.", 14f, white)
        card(result)
        card(heading("SCORING GUIDE\n\nThe 0–100 practice score rewards eliminations, damage, survival and placement using simple fixed ranges. It is a training indicator, not an official Free Fire rank or an objective skill measurement.", 13f, muted))
        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
        loadPrevious()
    }

    private fun field(page: LinearLayout, label: String, hint: String): EditText {
        val title = TextView(this).apply {
            text = label
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(cyan)
            setPadding(0, dp(5), 0, dp(6))
        }
        page.addView(title)
        val input = EditText(this).apply {
            this.hint = hint
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 15f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = rounded(panel, 12, Color.rgb(54, 67, 84), 1)
        }
        page.addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
        page.addView(android.view.View(this), LinearLayout.LayoutParams(1, dp(9)))
        return input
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
            result.text = "Please enter valid non-negative whole numbers. Placement must be at least 1."
            return
        }
        val eliminationPoints = (k * 8).coerceAtMost(24)
        val damagePoints = (d / 50).coerceAtMost(25)
        val survivalPoints = (s * 2).coerceAtMost(20)
        val placementPoints = when (p) { 1 -> 31; 2 -> 25; 3 -> 20; in 4..5 -> 15; in 6..10 -> 10; else -> 5 }
        val score = (eliminationPoints + damagePoints + survivalPoints + placementPoints).coerceIn(0, 100)
        val tips = mutableListOf<String>()
        if (k < 2) tips.add("Practise tracking and controlled bursts in the training ground.")
        if (d < 500) tips.add("Work on comfortable engagement distances and keeping your crosshair ready.")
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT, strokeWidth: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeWidth > 0) setStroke(dp(strokeWidth), stroke)
        }
}
