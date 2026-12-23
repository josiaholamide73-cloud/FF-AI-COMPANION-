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
    private val tips = listOf(
        "Aim control" to "Keep your crosshair near upper-chest level, use small controlled adjustments, and practise slowly in Training Ground.",
        "Movement" to "Use cover before rotating. Avoid crossing open areas when a safer route is available, and check your surroundings.",
        "Survival" to "Choose fights carefully. Heal and reload in safe moments, keep track of the zone, and avoid chasing every opponent.",
        "Teamwork" to "Share enemy locations clearly, stay close enough to support teammates, and coordinate before pushing.",
        "Loadout" to "Choose weapons that suit the range you prefer. Practise recoil control with one weapon at a time.",
        "Match review" to "Identify one decision that worked and one you would change. Practise that single improvement next time.",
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
        val logoRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val monogram = label("RK", 42f, Color.rgb(85, 224, 189), true).apply {
            typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD_ITALIC)
            setPadding(0, 0, 18, 0)
        }
        logoRow.addView(monogram)
        val wordmark = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wordmark.addView(label("ROHAN KISHIBE", 21f, Color.WHITE, true))
        wordmark.addView(label("RK  •  FREE FIRE COMPANION", 10f, Color.rgb(85, 224, 189), true))
        logoRow.addView(wordmark)
        page.addView(logoRow)
        page.addView(label("OFFLINE COACHING • ONLINE AI", 12f, Color.rgb(75, 225, 190), true))
        page.addView(label("Your practice hub", 22f, Color.WHITE, true))
        page.addView(label("Offline lessons work without internet. Online AI chat needs your own secure HTTPS backend. No API key is stored in this app.", 14f, Color.LTGRAY))
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(label("COACHING LESSONS", 16f, Color.rgb(75, 225, 190), true))
        answer = label("Choose a lesson to get a practical tip.", 15f, Color.WHITE)
        answer.setBackgroundColor(Color.rgb(24, 39, 52))
        answer.setPadding(16, 16, 16, 16)
        tips.forEach { (title, body) ->
            content.addView(Button(this).apply {
                text = title
                setOnClickListener { answer.text = "$title\n\n$body" }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        content.addView(answer)
        content.addView(label("ONLINE AI CHAT", 16f, Color.rgb(75, 225, 190), true))
        endpoint = EditText(this).apply {
            hint = "Secure HTTPS backend URL"
            setSingleLine(true)
            setText(getPreferences(MODE_PRIVATE).getString("backend_url", ""))
        }
        question = EditText(this).apply { hint = "Ask your AI coach…"; minLines = 2 }
        content.addView(endpoint)
        content.addView(question)
        val chatStatus = label("Not connected — configure a backend URL to enable AI replies.", 13f, Color.LTGRAY)
        content.addView(chatStatus)
        content.addView(Button(this).apply {
            text = "SEND TO AI COACH"
            setOnClickListener {
                val urlText = endpoint.text.toString().trim()
                val prompt = question.text.toString().trim()
                if (!urlText.startsWith("https://")) {
                    chatStatus.text = "Enter a secure HTTPS backend URL first."
                } else if (prompt.isEmpty()) {
                    chatStatus.text = "Type a message first."
                } else {
                    getPreferences(MODE_PRIVATE).edit().putString("backend_url", urlText).apply()
                    chatStatus.text = "Connecting…"
                    executor.execute {
                        try {
                            val connection = (URL(urlText).openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"
                                connectTimeout = 12000
                                readTimeout = 20000
                                doOutput = true
                                setRequestProperty("Content-Type", "application/json")
                            }
                            connection.outputStream.use { it.write(JSONObject().put("message", prompt).toString().toByteArray(Charsets.UTF_8)) }
                            val code = connection.responseCode
                            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
                            connection.disconnect()
                            if (code !in 200..299) throw Exception("Server returned HTTP $code")
                            val reply = JSONObject(body).optString("reply", "")
                            if (reply.isBlank()) throw Exception("Server response did not contain a reply")
                            runOnUiThread { chatStatus.text = reply }
                        } catch (error: Exception) {
                            runOnUiThread { chatStatus.text = "AI connection failed: ${error.message ?: "unknown error"}. Offline lessons remain available." }
                        }
                    }
                }
            }
        })
        content.addView(label("Live gameplay recognition is not connected. This companion does not claim to analyse the game screen.", 12f, Color.GRAY))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(page)
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
