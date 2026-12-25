package com.freefire.companion

import android.os.Bundle
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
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
    private lateinit var screenLauncher: ActivityResultLauncher<Intent>
    private lateinit var screenStatus: TextView
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val reply = intent?.getStringExtra(CaptureService.EXTRA_REPLY).orEmpty()
            if (reply.isNotBlank()) runOnUiThread { screenStatus.text = reply }
        }
    }
    private val tips = listOf(
        "01 · Aim and Accuracy" to "LEVEL: BEGINNER → ADVANCED\nGOAL: Build consistent, controlled aim.\n\nLESSON 1 — Crosshair placement: Keep your crosshair around the expected target height before an encounter.\nLESSON 2 — Tracking: Follow a moving target smoothly instead of making large, rushed corrections.\nLESSON 3 — Recoil awareness: Practise short bursts and learn how each weapon behaves.\nPRACTICE: Spend a short Training Ground session on accuracy first, then gradually add movement.\nCHECKPOINT: Can you keep your aim controlled while changing direction?",
        "02 · Movement and Positioning" to "LEVEL: BEGINNER → ADVANCED\nGOAL: Move with purpose and use cover.\n\nLESSON 1 — Cover: Plan where you will move next before leaving protection.\nLESSON 2 — Rotations: Watch the safe zone and choose routes with useful cover.\nLESSON 3 — Awareness: Check nearby surroundings and avoid predictable movement.\nPRACTICE: In a match, identify two safe cover points before rotating.\nCHECKPOINT: Did your movement leave you exposed unnecessarily?",
        "03 · Survival and Game Sense" to "LEVEL: INTERMEDIATE\nGOAL: Make better decisions throughout a match.\n\nLESSON 1 — Zone awareness: Check the map regularly and avoid late rotations.\nLESSON 2 — Resources: Keep track of healing items and ammunition.\nLESSON 3 — Fight selection: Consider your position, supplies and teammates before engaging.\nPRACTICE: Review one decision after each match.\nCHECKPOINT: What information would have helped you make a better decision?",
        "04 · Weapons and Loadouts" to "LEVEL: BEGINNER → INTERMEDIATE\nGOAL: Choose equipment that suits your play style.\n\nLESSON 1 — Range: Match weapon choices to the distances you prefer.\nLESSON 2 — Familiarity: Practise with a small selection of weapons rather than changing constantly.\nLESSON 3 — Balance: Consider range, reload time and team needs when choosing a loadout.\nPRACTICE: Use one familiar loadout for several matches and review what worked.\nCHECKPOINT: Which range did your loadout handle best?",
        "05 · Teamwork and Communication" to "LEVEL: INTERMEDIATE\nGOAL: Help your squad make coordinated decisions.\n\nLESSON 1 — Callouts: Share clear, useful enemy and zone information.\nLESSON 2 — Support: Stay close enough to help teammates without grouping carelessly.\nLESSON 3 — Coordination: Agree on a plan before moving or engaging.\nPRACTICE: Make concise callouts and check that teammates understand the plan.\nCHECKPOINT: Did your communication help the team act together?",
        "06 · Match Review and Improvement" to "LEVEL: INTERMEDIATE → ADVANCED\nGOAL: Turn match experience into a learning plan.\n\nLESSON 1 — Review: Recall the key decisions from the match.\nLESSON 2 — Identify: Choose one thing that worked and one thing to improve.\nLESSON 3 — Focus: Practise one improvement at a time instead of changing everything.\nPRACTICE: After a match, write one lesson and apply it in your next session.\nCHECKPOINT: Can you name one specific improvement to practise?",
        "07 · Fair Play and Account Safety" to "LEVEL: ALL PLAYERS\nGOAL: Keep your account and gameplay fair.\n\nLESSON 1 — Official controls: Use the game's normal settings and controls.\nLESSON 2 — Avoid cheats: Do not use modified clients, scripts, macros or automated aiming tools.\nLESSON 3 — Account safety: Never share passwords or verification codes.\nPRACTICE: Review your settings and keep your account credentials private.\nCHECKPOINT: Are your tools and settings compliant with the game's rules?"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        screenLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, CaptureService::class.java).apply {
                    putExtra(CaptureService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(CaptureService.EXTRA_PERMISSION_DATA, result.data)
                    putExtra(CaptureService.EXTRA_ENDPOINT, endpoint.text.toString().trim())
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent)
                else startService(serviceIntent)
                screenStatus.text = "Sharing started. Switch to Free Fire MAX. RK checks a frame about every 6 seconds."
            } else {
                screenStatus.text = "Screen sharing was cancelled. Nothing is being captured."
            }
        }
        val filter = IntentFilter(CaptureService.ACTION_ANALYSIS)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(screenReceiver, filter)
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
        content.addView(label("TRAINING ACADEMY · 7 MODULES", 16f, Color.rgb(75, 225, 190), true))
        answer = label("Choose a module to open its lessons, practice task and checkpoint. Modules work offline.", 15f, Color.WHITE)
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
            setText(getPreferences(MODE_PRIVATE).getString("backend_url", "https://ff-ai-companion-ks2m-7ahd742wc-josiah-9dc1.vercel.app/api/chat"))
        }
        question = EditText(this).apply { hint = "Ask your AI coach…"; minLines = 2 }
        content.addView(endpoint)
        content.addView(label("LIVE FREE FIRE MAX COMPANION", 16f, Color.rgb(75, 225, 190), true))
        content.addView(label("When you start sharing, Android asks for permission. RK sends a reduced still frame to your secure backend about every 6 seconds and displays its coaching reply. Stop sharing at any time.", 13f, Color.LTGRAY))
        screenStatus = label("Screen sharing is off. Start it only when you are ready.", 14f, Color.WHITE)
        content.addView(screenStatus)
        content.addView(Button(this).apply {
            text = "START LIVE SCREEN COACHING"
            setOnClickListener {
                val backend = endpoint.text.toString().trim()
                if (!backend.startsWith("https://")) {
                    screenStatus.text = "Enter a secure HTTPS /api/chat backend URL first."
                } else {
                    getPreferences(MODE_PRIVATE).edit().putString("backend_url", backend).apply()
                    val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    screenLauncher.launch(manager.createScreenCaptureIntent())
                }
            }
        })
        content.addView(Button(this).apply {
            text = "STOP SCREEN SHARING"
            setOnClickListener {
                startService(Intent(this@MainActivity, CaptureService::class.java).setAction(CaptureService.ACTION_STOP))
                screenStatus.text = "Screen sharing stopped."
            }
        })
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
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) {}
        executor.shutdownNow()
        super.onDestroy()
    }
}
