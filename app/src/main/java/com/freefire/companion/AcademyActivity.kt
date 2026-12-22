package com.freefire.companion

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

private data class AcademyLesson(
    val title: String,
    val level: String,
    val body: String,
    val drill: String
)

private data class AcademyModule(val title: String, val lessons: List<AcademyLesson>)

class AcademyActivity : AppCompatActivity() {
    private val bg = Color.rgb(11, 14, 20)
    private val panel = Color.rgb(23, 29, 40)
    private val white = Color.rgb(245, 247, 250)
    private val muted = Color.rgb(164, 175, 192)
    private val orange = Color.rgb(255, 112, 55)
    private val cyan = Color.rgb(47, 205, 214)
    private lateinit var progressText: TextView
    private lateinit var progressBar: TextView
    private lateinit var detailTitle: TextView
    private lateinit var detailBody: TextView
    private lateinit var detailDrill: TextView
    private lateinit var completeButton: Button
    private var selectedKey = ""

    private val modules = listOf(
        AcademyModule("01  •  FREE FIRE HISTORY", listOf(
            AcademyLesson("Origins and launch", "BEGINNER", "Free Fire is a mobile battle-royale game developed by 111dots Studio and published by Garena. It first launched in 2017. Its short matches, mobile-friendly design and character abilities helped it become widely recognised. Exact events, modes and availability can differ by region.", "Build a simple timeline: 2017 launch, later content updates, and the arrival of Free Fire MAX in 2021."),
            AcademyLesson("How the game evolved", "BEGINNER", "Over time, Free Fire expanded with new characters, weapons, maps, modes, interface changes, collaborations and competitive events. Updates can change balance and availability, so older guides may not match the current version.", "When reading an old guide, check its date and compare the advice with the current in-game descriptions."),
            AcademyLesson("Free Fire MAX and the wider game", "INTERMEDIATE", "Free Fire MAX arrived in 2021 with enhanced visual presentation for supported devices. Availability and performance depend on device, region and the current publisher release. Do not assume every visual or feature difference changes the underlying strategy.", "Compare the settings and performance options available on your own device. Choose stable performance over visual effects that cause lag."),
            AcademyLesson("Esports and community", "INTERMEDIATE", "Free Fire grew a competitive scene with organised tournaments, teams, creators and regional communities. Tournament rules, formats and schedules change over time; use official Garena and tournament announcements for current details.", "Watch a recent competitive match and note how teams rotate, share information and choose fights.")
        )),
        AcademyModule("02  •  GETTING STARTED", listOf(
            AcademyLesson("Battle royale basics", "BEGINNER", "A battle-royale match rewards survival, awareness and good decisions. Learn the match objective, safe-zone rules, item collection and how the match area changes. Winning is not only about getting eliminations.", "After a match, write down one good decision and one decision you would change."),
            AcademyLesson("Controls and HUD familiarity", "BEGINNER", "Learn what each on-screen control does before changing its position. A comfortable layout should let you move, look around and use the game's actions without accidental presses. There is no single best layout for everyone.", "In the training area, practise each control slowly, then repeat until the layout feels familiar."),
            AcademyLesson("Settings and performance", "BEGINNER", "Sensitivity, graphics and control settings are personal and device-dependent. Make one small adjustment at a time. Stable frame rate and reliable touch response are more useful than copying another player's settings.", "Record your current settings, change only one value, and compare comfort in the same practice drill.")
        )),
        AcademyModule("03  •  MODES AND OBJECTIVES", listOf(
            AcademyLesson("Battle Royale", "BEGINNER", "Battle Royale focuses on looting, rotating, positioning and surviving as the play area changes. Decide when to avoid a fight and when an engagement has a clear advantage.", "Play a match with a focus on safe rotations and cover rather than chasing every encounter."),
            AcademyLesson("Clash Squad", "BEGINNER", "Clash Squad is a round-based team mode. Economy choices, team roles, communication and coordinated movement matter. Learn the purchase options and round rules shown in your current version.", "Before a round, agree with teammates on a simple plan and review whether the team followed it."),
            AcademyLesson("Limited-time and special modes", "INTERMEDIATE", "Special modes may introduce different rules, maps or objectives and can rotate in and out. Read the in-game mode description instead of assuming standard Battle Royale rules apply.", "Identify the special rule before the match and choose a strategy that fits that objective.")
        )),
        AcademyModule("04  •  WEAPONS AND EQUIPMENT", listOf(
            AcademyLesson("Weapon classes", "BEGINNER", "Weapons have different ranges, handling and roles. Compare the in-game statistics and test recoil, reload time and comfort in the training area. A weapon's usefulness depends on distance and your control.", "Test two weapon classes at the same range and note which one you can control more consistently."),
            AcademyLesson("Recoil and firing discipline", "INTERMEDIATE", "Repeated shots can move a weapon's aim. Learn the recoil pattern through safe practice and avoid holding fire when your aim is no longer controlled. Use the firing style that suits the weapon and distance.", "Practise short, controlled firing sessions at a stationary target, focusing on consistency."),
            AcademyLesson("Attachments, healing and utility", "INTERMEDIATE", "Attachments can change weapon handling, while healing and utility items support survival and team play. Read each item's current description because effects and availability can change with updates.", "After a match, review whether you carried useful equipment for the situations you faced.")
        )),
        AcademyModule("05  •  CHARACTERS AND ABILITIES", listOf(
            AcademyLesson("Understanding character skills", "BEGINNER", "Characters may have active or passive abilities with different conditions and cooldowns. Read the exact in-game skill description and note whether it supports movement, recovery, information or team utility.", "Choose one ability and explain when it helps and when it is not useful."),
            AcademyLesson("Building a balanced combination", "INTERMEDIATE", "A useful skill combination supports a clear playstyle and your team's needs. Avoid selecting abilities only because they are popular. Check compatibility, current rules and cooldowns in the game.", "Create a combination for a team-support role and explain the purpose of each skill."),
            AcademyLesson("Keeping up with balance changes", "ADVANCED", "Character abilities can be adjusted. Old tier lists and videos may be outdated. Check update notes and in-game descriptions before relying on older recommendations.", "Compare one older guide with the current skill description and list any differences.")
        )),
        AcademyModule("06  •  MAP KNOWLEDGE", listOf(
            AcademyLesson("Learning map layouts", "BEGINNER", "Recognise major named areas, roads, elevation, buildings and open spaces. Map knowledge helps you estimate travel choices and avoid being surprised by difficult terrain.", "Choose one map and learn three landmarks and two covered routes between them."),
            AcademyLesson("Rotations and safe-zone planning", "INTERMEDIATE", "Check the safe zone early and plan a route that uses available cover. Late rotations can force rushed decisions. The safest route is not always the shortest route.", "During a match, check the map regularly and plan your next move before the zone becomes urgent."),
            AcademyLesson("Positioning and terrain", "ADVANCED", "High ground, cover, sightlines and nearby escape routes affect an engagement. Avoid staying in a position with no safe way to reposition.", "After an encounter, identify the nearest cover and one alternative route you could have used.")
        )),
        AcademyModule("07  •  AIM AND HEADSHOT FUNDAMENTALS", listOf(
            AcademyLesson("Crosshair placement", "BEGINNER", "Keep your aim near the area where an opponent could appear rather than pointing at the ground while moving. Good crosshair placement reduces the amount of correction needed when a target appears.", "Move around the training area while keeping your aim at a consistent, sensible height."),
            AcademyLesson("Controlled headshot practice", "INTERMEDIATE", "Headshot consistency comes from aim control, timing and practice. Use the training area to learn the response of your chosen weapon. Avoid extreme sensitivity changes or expecting one technique to work for every weapon.", "Practise short, controlled aim adjustments on stationary targets. Stop and reset when your control becomes inconsistent."),
            AcademyLesson("Tracking and target transitions", "ADVANCED", "Tracking means keeping your aim aligned with a moving target. Smooth, measured corrections are usually easier to control than repeated large movements. Target transitions should be deliberate, not rushed.", "Use a training drill that moves between stationary targets and focus on smooth transitions.")
        )),
        AcademyModule("08  •  MOVEMENT AND SURVIVAL", listOf(
            AcademyLesson("Movement fundamentals", "BEGINNER", "Learn to move with purpose: use cover, avoid predictable routes and understand when to pause and observe. Unnecessary movement can reveal your position.", "Travel between two points using cover and pause briefly to check your surroundings."),
            AcademyLesson("Cover and repositioning", "INTERMEDIATE", "Use terrain and structures to reduce exposure. After revealing your position, consider whether you should reposition. Avoid remaining in the same exposed spot for too long.", "Practise moving from one covered position to another while keeping an escape route in mind."),
            AcademyLesson("Survival decisions", "ADVANCED", "Not every encounter is worth taking. Consider your equipment, health, zone timing, teammate position and available cover before committing to a fight.", "Review one fight you took and decide whether avoiding it would have improved your position.")
        )),
        AcademyModule("09  •  TEAMWORK AND COMMUNICATION", listOf(
            AcademyLesson("Team roles", "BEGINNER", "Teams work better when players understand their responsibilities, such as scouting, support, coordinating movement or watching a route. Roles should adapt to the match rather than become rigid rules.", "Agree on a simple team plan before the next squad match."),
            AcademyLesson("Clear callouts", "INTERMEDIATE", "Useful callouts are brief and specific: share a landmark, direction, threat or intended movement. Avoid flooding voice chat with guesses or unrelated comments.", "Practise giving one short, useful callout whenever your team needs to make a decision."),
            AcademyLesson("Supporting teammates", "ADVANCED", "Team support includes sharing information, coordinating resources and checking whether a teammate can be helped safely. A rushed rescue can put more players at risk.", "After a team match, review one moment where communication helped or could have been clearer.")
        )),
        AcademyModule("10  •  RANKED AND MATCH REVIEW", listOf(
            AcademyLesson("Understanding ranked play", "INTERMEDIATE", "Ranked systems reward match performance according to rules that can change. Learn the current scoring explanation in the game. Do not confuse a single match result with your overall ability.", "Set one process goal for a session, such as better rotations or clearer communication."),
            AcademyLesson("Reviewing performance", "INTERMEDIATE", "Use match results and your own observations to find repeat patterns. A useful review identifies one strength and one practical improvement, rather than blaming teammates or luck.", "Use Match Review and choose one suggested drill to practise next."),
            AcademyLesson("Building a training routine", "ADVANCED", "Short, focused practice is easier to evaluate than changing many skills at once. Rotate between aim, movement, awareness and teamwork. Take breaks and keep practice balanced.", "Choose one skill for the next session and track whether the same drill feels more consistent.")
        )),
        AcademyModule("11  •  FAIR PLAY, SAFETY AND ACCOUNT SECURITY", listOf(
            AcademyLesson("Fair play and game rules", "BEGINNER", "Use the official game client and play within the game's rules. Avoid cheats, modified clients, scripts and services that promise unfair advantages; they can compromise accounts and lead to penalties.", "Review the current official rules and keep your account credentials private."),
            AcademyLesson("Account security", "BEGINNER", "Use a strong, unique password for the account linked to your game and secure the linked email or social account. Never share verification codes or sign-in details.", "Check that your recovery details are current and do not share one-time codes."),
            AcademyLesson("Healthy gaming habits", "BEGINNER", "Balance gaming with sleep, school, movement and other activities. Take breaks, especially when frustrated, and keep spending decisions within a sensible limit with a trusted adult's guidance when needed.", "Set a reasonable session limit and take a short break between matches.")
        ))
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(30))
            setBackgroundColor(bg)
        }
        page.addView(label("SKILL ACADEMY", 25f, white, true))
        page.addView(label("FREE FIRE • COMPLETE LEARNING LIBRARY", 11f, cyan, true))
        page.addView(label("History, fundamentals and advanced practice. Lessons are educational; exact game features can change with updates and by region.", 13f, muted).apply { setPadding(0, dp(10), 0, dp(14)) })

        val progress = cardColumn()
        progress.addView(label("YOUR LEARNING PROGRESS", 13f, cyan, true))
        progressText = label("", 14f, white, true)
        progressBar = label("", 12f, orange, true)
        progress.addView(progressText)
        progress.addView(progressBar)
        addCard(page, progress, cyan)
        refreshProgress()

        detailTitle = label("SELECT A LESSON", 17f, orange, true)
        detailBody = label("Open any lesson below to read the explanation.", 13f, white)
        detailDrill = label("", 13f, cyan)
        completeButton = Button(this).apply {
            text = "MARK LESSON COMPLETE"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(35, 112, 126), 12)
            isEnabled = false
            setOnClickListener { markSelectedComplete() }
        }
        val detail = cardColumn()
        detail.addView(detailTitle)
        detail.addView(detailBody.apply { setPadding(0, dp(8), 0, dp(8)) })
        detail.addView(detailDrill)
        detail.addView(completeButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
        addCard(page, detail, orange)

        modules.forEach { module ->
            page.addView(label(module.title, 13f, cyan, true).apply { setPadding(0, dp(12), 0, dp(7)) })
            module.lessons.forEach { lesson ->
                val key = keyFor(lesson)
                val button = Button(this).apply {
                    text = (if (isComplete(key)) "✓  " else "›  ") + lesson.title + "  •  " + lesson.level
                    isAllCaps = false
                    gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                    textSize = 13f
                    setTextColor(white)
                    background = rounded(panel, 12, Color.rgb(43, 53, 69), 1)
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    setOnClickListener { showLesson(lesson) }
                }
                page.addView(button, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))
                page.addView(View(this), LinearLayout.LayoutParams(1, dp(6)))
            }
        }

        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        scroll.addView(page)
        setContentView(scroll)
    }

    private fun showLesson(lesson: AcademyLesson) {
        selectedKey = keyFor(lesson)
        detailTitle.text = lesson.title + "  •  " + lesson.level
        detailBody.text = lesson.body
        detailDrill.text = "PRACTICE: " + lesson.drill
        completeButton.isEnabled = true
        completeButton.text = if (isComplete(selectedKey)) "✓  COMPLETED — MARK AGAIN" else "MARK LESSON COMPLETE"
    }

    private fun markSelectedComplete() {
        if (selectedKey.isBlank()) return
        getSharedPreferences("academy_progress", MODE_PRIVATE).edit().putBoolean(selectedKey, true).apply()
        completeButton.text = "✓  COMPLETED"
        refreshProgress()
        recreate()
    }

    private fun isComplete(key: String): Boolean =
        getSharedPreferences("academy_progress", MODE_PRIVATE).getBoolean(key, false)

    private fun refreshProgress() {
        val total = modules.sumOf { it.lessons.size }
        val done = modules.sumOf { module -> module.lessons.count { isComplete(keyFor(it)) } }
        progressText.text = "$done of $total lessons completed"
        val percent = if (total == 0) 0 else done * 100 / total
        progressBar.text = "[$percent%] " + "▰".repeat(percent / 10) + "▱".repeat(10 - percent / 10)
    }

    private fun keyFor(lesson: AcademyLesson) = lesson.title.lowercase().replace(Regex("[^a-z0-9]+"), "_")

    private fun cardColumn() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun addCard(parent: LinearLayout, content: LinearLayout, accent: Int) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = rounded(panel, 18, accent, 1)
            addView(content)
        }
        parent.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(10)))
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT, width: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (width > 0) setStroke(dp(width), stroke)
        }
}
