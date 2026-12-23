package com.freefire.companion

import android.os.Bundle
import android.graphics.Color
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var answer: TextView
    private lateinit var endpoint: EditText
    private lateinit var question: EditText
    private val executor = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("ff_companion", MODE_PRIVATE) }
    private val tips = listOf(
        "01 · Aim and Accuracy" to "GOAL: Build controlled aim.\n\nCrosshair placement: keep aim around expected target height.\nTracking: follow moving targets smoothly.\nRecoil awareness: practise controlled bursts.\nPRACTICE: Use a short Training Ground session.\nCHECKPOINT: Can you keep aim controlled while moving?",
        "02 · Movement and Positioning" to "GOAL: Move with purpose and use cover.\n\nPlan cover before rotating. Watch the safe zone. Check surroundings and avoid predictable routes.\nPRACTICE: Identify two safe cover points.\nCHECKPOINT: Did your movement leave you exposed?",
        "03 · Survival and Game Sense" to "GOAL: Make better match decisions.\n\nWatch the zone, manage supplies and choose engagements based on position and team support.\nPRACTICE: Review one decision after each match.\nCHECKPOINT: What information would have helped?",
        "04 · Weapons and Loadouts" to "GOAL: Choose equipment that suits your play style.\n\nMatch weapons to range. Learn a small selection well. Consider reload time and team needs.\nPRACTICE: Use a familiar loadout for several matches.\nCHECKPOINT: Which range did it handle best?",
        "05 · Teamwork and Communication" to "GOAL: Help your squad coordinate.\n\nGive clear callouts, share zone information and agree on plans. Stay close enough to support teammates.\nPRACTICE: Make concise callouts.\nCHECKPOINT: Did communication help your team?",
        "06 · Match Review and Improvement" to "GOAL: Turn experience into a learning plan.\n\nRecall key decisions. Identify one strength and one improvement. Practise one change at a time.\nPRACTICE: Record one lesson after a match.\nCHECKPOINT: What will you improve next?",
        "07 · Fair Play and Account Safety" to "GOAL: Keep gameplay fair and your account safe.\n\nUse official controls. Avoid modified clients, scripts and automated aiming tools. Never share passwords or verification codes.\nPRACTICE: Review account safety.\nCHECKPOINT: Are your tools compliant with game rules?"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(10, 18, 27))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value; textSize = size; setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, 8, 0, 8)
            }
        fun field(hintText: String): EditText = EditText(this).apply {
            hint = hintText
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
        }
        content.addView(label("RK", 42f, Color.rgb(85, 224, 189), true))
        content.addView(label("ROHAN KISHIBE  •  FREE FIRE COMPANION", 18f, Color.WHITE, true))
        content.addView(label("OFFLINE COACHING HUB", 12f, Color.rgb(85, 224, 189), true))
        content.addView(label("Lessons and match reviews are stored on this device. This app does not automate gameplay.", 14f, Color.LTGRAY))
        content.addView(label("TRAINING ACADEMY · 7 MODULES", 16f, Color.rgb(85, 224, 189), true))
        answer = label("Choose a module to open its lesson and practice task.", 15f, Color.WHITE)
        answer.setBackgroundColor(Color.rgb(24, 39, 52))
        answer.setPadding(16, 16, 16, 16)
        tips.forEachIndexed { index, item ->
            content.addView(Button(this).apply {
                text = item.first + if (prefs.getBoolean("lesson_" + index, false)) "  ✓" else ""
                setOnClickListener {
                    answer.text = item.first + "\n\n" + item.second + "\n\nProgress: " +
                        if (prefs.getBoolean("lesson_" + index, false)) "Completed" else "Not completed"
                    content.findViewWithTag<Button>("complete_lesson")?.let { content.removeView(it) }
                    val complete = Button(this@MainActivity).apply {
                        tag = "complete_lesson"
                        text = "MARK THIS MODULE COMPLETE"
                        setOnClickListener {
                            prefs.edit().putBoolean("lesson_" + index, true).apply()
                            answer.text = item.first + "\n\nModule completed and saved on this device."
                            text = "MODULE COMPLETED ✓"
                        }
                    }
                    val answerIndex = content.indexOfChild(answer)
                    content.addView(complete, answerIndex + 1)
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        content.addView(answer)

        content.addView(label("MATCH REVIEW · OFFLINE", 16f, Color.rgb(85, 224, 189), true))
        content.addView(label("Enter the results shown in your match summary. This is a practice indicator, not an official rank.", 13f, Color.LTGRAY))
        val kills = field("Eliminations")
        val damage = field("Damage")
        val placement = field("Placement (1 = first)")
        val survival = field("Survival time in minutes")
        content.addView(kills); content.addView(damage); content.addView(placement); content.addView(survival)
        val review = label(prefs.getString("last_review", "No saved review yet.") ?: "No saved review yet.", 14f, Color.WHITE)
        content.addView(review)
        content.addView(Button(this).apply {
            text = "SAVE MATCH REVIEW"
            setOnClickListener {
                val k = kills.text.toString().toIntOrNull()
                val d = damage.text.toString().toIntOrNull()
                val p = placement.text.toString().toIntOrNull()
                val s = survival.text.toString().toIntOrNull()
                if (k == null || d == null || p == null || s == null || k < 0 || d < 0 || p !in 1..100 || s < 0) {
                    review.text = "Enter valid values. Eliminations, damage and survival must be 0 or higher; placement must be 1–100."
                } else {
                    val score = MatchScoring.score(k, d, p, s)
                    val advice = when {
                        p > 10 -> "Focus: safer rotations, cover and zone awareness."
                        k == 0 -> "Focus: controlled aim practice and safer engagement choices."
                        d < k * 100 -> "Focus: weapon familiarity and accuracy practice."
                        s < 10 -> "Focus: resource management and survival decisions."
                        else -> "Focus: positioning and team communication."
                    }
                    val summary = "Practice score: " + score + "/100\nEliminations: " + k + " · Damage: " + d +
                        " · Placement: " + p + " · Survival: " + s + " min\n" + advice
                    prefs.edit().putString("last_review", summary).apply()
                    review.text = summary
                }
            }
        })

        content.addView(label("OPTIONAL ONLINE AI CHAT", 16f, Color.rgb(85, 224, 189), true))
        content.addView(label("Requires your own secure HTTPS backend. No API key is included.", 13f, Color.LTGRAY))
        endpoint = EditText(this).apply {
            hint = "Secure HTTPS backend URL"
            setSingleLine(true)
            setText(prefs.getString("backend_url", ""))
        }
        question = EditText(this).apply { hint = "Ask your coach"; minLines = 2 }
        val chatStatus = label("Not connected. Offline lessons remain available.", 13f, Color.LTGRAY)
        content.addView(endpoint); content.addView(question); content.addView(chatStatus)
        content.addView(Button(this).apply {
            text = "SEND TO AI COACH"
            setOnClickListener {
                val target = endpoint.text.toString().trim()
                val prompt = question.text.toString().trim()
                if (!target.startsWith("https://") || target.length > 2048) {
                    chatStatus.text = "Enter a valid HTTPS backend URL."
                } else if (prompt.isBlank()) {
                    chatStatus.text = "Type a question first."
                } else {
                    prefs.edit().putString("backend_url", target).apply()
                    chatStatus.text = "Connecting…"
                    executor.execute {
                        var conn: HttpURLConnection? = null
                        try {
                            conn = (URL(target).openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"; connectTimeout = 10000; readTimeout = 15000
                                doOutput = true
                                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                            }
                            conn.outputStream.use { it.write(JSONObject().put("message", prompt).toString().toByteArray(Charsets.UTF_8)) }
                            val code = conn.responseCode
                            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
                            if (code !in 200..299) throw IllegalStateException("Backend returned HTTP " + code)
                            val reply = JSONObject(body).optString("reply").trim()
                            if (reply.isBlank()) throw IllegalStateException("Response must contain a non-empty reply field")
                            runOnUiThread { chatStatus.text = reply }
                        } catch (ex: Exception) {
                            runOnUiThread { chatStatus.text = "AI connection failed: " + (ex.message ?: "unknown error") + ". Offline coaching remains available." }
                        } finally { conn?.disconnect() }
                    }
                }
            }
        })
        content.addView(label("NOT AVAILABLE IN THIS BUILD", 16f, Color.rgb(85, 224, 189), true))
        content.addView(label("Live enemy detection, headshot recognition, crosshair measurement and online AI vision are not connected. Screen-capture permission alone does not analyse gameplay.", 13f, Color.LTGRAY))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(page)
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}

internal object MatchScoring {
    fun score(eliminations: Int, damage: Int, placement: Int, survivalMinutes: Int): Int {
        require(eliminations >= 0 && damage >= 0 && placement in 1..100 && survivalMinutes >= 0)
        val kills = (eliminations * 8).coerceAtMost(32)
        val damagePoints = (damage / 25).coerceAtMost(28)
        val placementPoints = ((101 - placement) * 0.3).toInt().coerceIn(0, 30)
        val survivalPoints = (survivalMinutes / 2).coerceAtMost(10)
        return (kills + damagePoints + placementPoints + survivalPoints).coerceIn(0, 100)
    }
}
