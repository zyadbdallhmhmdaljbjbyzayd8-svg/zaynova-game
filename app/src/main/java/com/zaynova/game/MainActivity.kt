package com.zaynova.game

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var matchView: MatchEngineView
    private lateinit var matchControlsBar: LinearLayout
    private lateinit var panelScroll: ScrollView
    private lateinit var panelContent: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var guideText: TextView
    private lateinit var pack: JSONObject

    private var gp = 215000
    private var coins = 100
    private var teamPower = 3150
    private var clubName = "ZAYED NOVA ESPORTS"
    private var captain = "zaeyd11"
    private var inviteCode = "M-CALKMCPQAQD"
    private var inMatch = false
    private var matchSecondsLeft = 90
    private var frameTick = 0

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (inMatch) {
                matchView.stepFrame()
                frameTick++
                if (frameTick >= 60) {
                    frameTick = 0
                    if (matchSecondsLeft > 0) {
                        matchSecondsLeft--
                    } else {
                        finishMatch()
                    }
                }
            }
            handler.postDelayed(this, 16L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("zaynova_full_prefs", Context.MODE_PRIVATE)
        val rawPack = assets.open("zaynova_pack.json").bufferedReader().use { it.readText() }
        pack = JSONObject(rawPack)

        gp = prefs.getInt("gp", pack.optInt("gp", 215000))
        coins = prefs.getInt("coins", pack.optInt("coins", 100))
        teamPower = prefs.getInt("team_power", pack.optInt("base_power", 3150))
        clubName = prefs.getString("club_name", pack.optString("club", "ZAYED NOVA ESPORTS")) ?: "ZAYED NOVA ESPORTS"
        captain = prefs.getString("captain", pack.optString("captain", "zaeyd11")) ?: "zaeyd11"
        inviteCode = pack.optString("invite_code", "M-CALKMCPQAQD")

        val matchDuration = pack.optJSONObject("match_config")?.optInt("duration_seconds", 90) ?: 90
        matchSecondsLeft = matchDuration
        val friction = pack.optJSONObject("match_config")?.optDouble("ball_friction", 0.982)?.toFloat() ?: 0.982f

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#060A14"))
        }

        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0D1322"))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 12, 20, 12)
        }
        refreshTopBar()

        val tabsScroll = HorizontalScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0A101D"))
            isHorizontalScrollBarEnabled = false
        }
        val tabsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12, 6, 12, 6)
        }

        val sections = listOf(
            "النادي",
            "المباريات",
            "فريقي",
            "العقود",
            "المتجر",
            "المهمات",
            "الأكاديمية",
            "الإضافات",
            "البيانات"
        )
        for (sec in sections) {
            val btn = Button(this).apply {
                text = sec
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setOnClickListener {
                    exitMatchMode()
                    renderSection(sec, prefs)
                }
            }
            tabsBar.addView(btn)
        }
        tabsScroll.addView(tabsBar)

        val centerFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        matchView = MatchEngineView(this, friction) { home, away, stamina, tactic, homeScored, _ ->
            if (homeScored) {
                gp += 500
                prefs.edit().putInt("gp", gp).apply()
                refreshTopBar()
            }
            if (inMatch) {
                guideText.text = "الوقت: ${matchSecondsLeft}ث | النتيجة: $home - $away | الطاقة: $stamina% | التكتيك: $tactic"
            }
        }.apply {
            setTeamPower(teamPower)
            visibility = View.GONE
        }

        panelContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(24, 16, 24, 16)
        }
        panelScroll = ScrollView(this).apply {
            addView(panelContent)
        }

        matchControlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#CC0D1322"))
            setPadding(12, 8, 12, 8)
            visibility = View.GONE
        }
        setupMatchControls(prefs)

        val ctrlParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        )

        centerFrame.addView(panelScroll)
        centerFrame.addView(matchView)
        centerFrame.addView(matchControlsBar, ctrlParams)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0A0F1C"))
            setPadding(20, 8, 20, 12)
        }

        val backBtn = Button(this).apply {
            text = "< العودة"
            textSize = 13f
            setBackgroundColor(Color.parseColor("#0284C7"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                exitMatchMode()
                renderSection("النادي", prefs)
            }
        }

        guideText = TextView(this).apply {
            text = "دليل الوضع — $clubName ($captain | $inviteCode)"
            textSize = 12f
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        bottomBar.addView(backBtn)
        bottomBar.addView(guideText)

        root.addView(topBar)
        root.addView(tabsScroll)
        root.addView(centerFrame)
        root.addView(bottomBar)

        setContentView(root)
        renderSection("النادي", prefs)
    }

    private fun finishMatch() {
        exitMatchMode()
        gp += 1000
        getSharedPreferences("zaynova_full_prefs", Context.MODE_PRIVATE).edit().putInt("gp", gp).apply()
        refreshTopBar()
        panelContent.removeAllViews()
        addInfoCard("🏁 انتهت المباراة! تم إضافة مكافأة +1000 GP إلى رصيد $clubName.")
        addCardButton("لعب مباراة جديدة") { startMatchMode() }
    }

    private fun exitMatchMode() {
        inMatch = false
        matchView.visibility = View.GONE
        matchControlsBar.visibility = View.GONE
        panelScroll.visibility = View.VISIBLE
    }

    private fun refreshTopBar() {
        topBar.removeAllViews()
        val coinsTv = TextView(this).apply {
            text = "🪙 $coins"
            setTextColor(Color.parseColor("#FBBF24"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 24, 0)
        }
        val gpTv = TextView(this).apply {
            text = "Ⓖ $gp"
            setTextColor(Color.parseColor("#60A5FA"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 24, 0)
        }
        val powerTv = TextView(this).apply {
            text = "⚡ $teamPower"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val clubTv = TextView(this).apply {
            text = "$clubName | $captain"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
        }
        topBar.addView(coinsTv)
        topBar.addView(gpTv)
        topBar.addView(powerTv)
        topBar.addView(clubTv)
    }

    private fun renderSection(section: String, prefs: android.content.SharedPreferences) {
        panelContent.removeAllViews()
        refreshTopBar()
        guideText.text = "دليل الوضع — القسم الحالي: $section"

        when (section) {
            "النادي" -> {
                addInfoCard("النادي: $clubName\nالقائد: $captain | الرمز: $inviteCode\nقوة الفريق: $teamPower")
                val clubInput = EditText(this).apply {
                    hint = "اسم النادي الخاص بك"
                    setText(clubName)
                    setTextColor(Color.WHITE)
                    setHintTextColor(Color.GRAY)
                }
                val capInput = EditText(this).apply {
                    hint = "اسم القائد"
                    setText(captain)
                    setTextColor(Color.WHITE)
                    setHintTextColor(Color.GRAY)
                }
                panelContent.addView(clubInput)
                panelContent.addView(capInput)
                addCardButton("حفظ واعتماد بيانات النادي") {
                    clubName = clubInput.text.toString().trim().ifEmpty { "ZAYED NOVA ESPORTS" }
                    captain = capInput.text.toString().trim().ifEmpty { "zaeyd11" }
                    prefs.edit().putString("club_name", clubName).putString("captain", captain).apply()
                    refreshTopBar()
                    addInfoCard("✅ تم تحديث النادي: $clubName ($captain)")
                }
                addCardButton("بدء مباراة فورية الآن") { startMatchMode() }
            }
            "المباريات" -> {
                val modes = pack.optJSONArray("modes")
                for (i in 0 until (modes?.length() ?: 0)) {
                    val m = modes?.optJSONObject(i) ?: continue
                    val title = m.optString("title")
                    val desc = m.optString("desc")
                    addCardButton("$title — $desc") { startMatchMode() }
                }
            }
            "فريقي" -> {
                addInfoCard("قوة الفريق الحالية: $teamPower")
                val squad = pack.optJSONArray("squad")
                for (i in 0 until (squad?.length() ?: 0)) {
                    val p = squad?.optJSONObject(i) ?: continue
                    addInfoCard("اللاعب: ${p.optString("name")} | المركز: ${p.optString("pos")} | التقييم: ${p.optInt("ovr")}")
                }
                addCardButton("طقم أزرق وذهبي") { matchView.applyKitColors("#0284C7", "#FACC15") }
                addCardButton("طقم قرمزي وأبيض") { matchView.applyKitColors("#DC2626", "#FFFFFF") }
            }
            "العقود" -> {
                val agents = pack.optJSONArray("agents")
                for (i in 0 until (agents?.length() ?: 0)) {
                    val a = agents?.optJSONObject(i) ?: continue
                    val name = a.optString("name")
                    val costGp = a.optInt("cost_gp", 2000)
                    val player = a.optString("player")
                    val bonus = a.optInt("power_bonus", 20)
                    addCardButton("$name — $player ($costGp GP | +$bonus قوة)") {
                        if (gp >= costGp) {
                            gp -= costGp
                            teamPower += bonus
                            matchView.setTeamPower(teamPower)
                            prefs.edit().putInt("gp", gp).putInt("team_power", teamPower).apply()
                            refreshTopBar()
                            addInfoCard("🎉 تم التوقيع مع: $player (قوة الفريق الآن: $teamPower)")
                        } else {
                            addInfoCard("⚠️ رصيد GP غير كافٍ.")
                        }
                    }
                }
            }
            "المتجر" -> {
                val items = pack.optJSONArray("store_items")
                for (i in 0 until (items?.length() ?: 0)) {
                    val item = items?.optJSONObject(i) ?: continue
                    val name = item.optString("name")
                    val costCoins = item.optInt("cost_coins", 30)
                    val rewardGp = item.optInt("reward_gp", 1500)
                    val bonus = item.optInt("power_bonus", 10)
                    addCardButton("$name ($costCoins عملة -> +$rewardGp GP و +$bonus قوة)") {
                        if (coins >= costCoins) {
                            coins -= costCoins
                            gp += rewardGp
                            teamPower += bonus
                            matchView.setTeamPower(teamPower)
                            prefs.edit().putInt("coins", coins).putInt("gp", gp).putInt("team_power", teamPower).apply()
                            refreshTopBar()
                            addInfoCard("✅ تم الشراء وإضافة +$rewardGp GP و +$bonus قوة.")
                        } else {
                            addInfoCard("⚠️ رصيد العملات غير كافٍ.")
                        }
                    }
                }
            }
            "المهمات" -> {
                val missions = pack.optJSONArray("missions")
                for (i in 0 until (missions?.length() ?: 0)) {
                    val mText = missions?.optString(i) ?: continue
                    addCardButton("إتمام: $mText") {
                        gp += 1500
                        coins += 15
                        prefs.edit().putInt("gp", gp).putInt("coins", coins).apply()
                        refreshTopBar()
                        addInfoCard("🏆 تم استلام المكافأة (+1500 GP و +15 عملة).")
                    }
                }
            }
            "الأكاديمية" -> {
                val drills = pack.optJSONArray("academy_drills")
                for (i in 0 until (drills?.length() ?: 0)) {
                    val drill = drills?.optString(i) ?: continue
                    addCardButton("تدريب: $drill (+1000 GP و +5 قوة)") {
                        gp += 1000
                        teamPower += 5
                        matchView.setTeamPower(teamPower)
                        prefs.edit().putInt("gp", gp).putInt("team_power", teamPower).apply()
                        refreshTopBar()
                        addInfoCard("🎯 تم إكمال التدريب (+1000 GP و +5 قوة).")
                    }
                }
            }
            "الإضافات" -> {
                addInfoCard("المستخدم: $captain | رمز الدعوة: $inviteCode\nوضع التشغيل: بيانات مدمجة ومشفرة محلياً")
                addCardButton("ضبط التكتيك: هجوم") { matchView.setTactic("هجوم") }
                addCardButton("ضبط التكتيك: دفاع") { matchView.setTactic("دفاع") }
                addCardButton("ضبط التكتيك: متوازن") { matchView.setTactic("متوازن") }
            }
            "البيانات" -> {
                val raw = assets.open("zaynova_pack.json").bufferedReader().use { it.readText() }
                addInfoCard(raw)
            }
        }
    }

    private fun startMatchMode() {
        inMatch = true
        frameTick = 0
        matchSecondsLeft = pack.optJSONObject("match_config")?.optInt("duration_seconds", 90) ?: 90
        matchView.setTeamPower(teamPower)
        panelScroll.visibility = View.GONE
        matchView.visibility = View.VISIBLE
        matchControlsBar.visibility = View.VISIBLE
        matchView.resetMatch()
        guideText.text = "الوقت: ${matchSecondsLeft}ث — المباراة جارية"
    }

    private fun setupMatchControls(prefs: android.content.SharedPreferences) {
        val passBtn = Button(this).apply { text = "تمرير"; setOnClickListener { matchView.triggerPass() } }
        val shootBtn = Button(this).apply { text = "تسديد"; setOnClickListener { matchView.triggerShot() } }
        val sprintBtn = Button(this).apply { text = "انطلاق"; setOnClickListener { matchView.toggleSprint() } }
        val tacticBtn = Button(this).apply {
            text = "تكتيك"
            setOnClickListener {
                val list = listOf("متوازن", "هجوم", "دفاع")
                val nextIdx = (prefs.getInt("tactic_idx", 0) + 1) % list.size
                prefs.edit().putInt("tactic_idx", nextIdx).apply()
                matchView.setTactic(list[nextIdx])
            }
        }
        val resetBtn = Button(this).apply {
            text = "إعادة"
            setOnClickListener {
                frameTick = 0
                matchSecondsLeft = pack.optJSONObject("match_config")?.optInt("duration_seconds", 90) ?: 90
                matchView.resetMatch()
            }
        }

        matchControlsBar.addView(passBtn)
        matchControlsBar.addView(shootBtn)
        matchControlsBar.addView(sprintBtn)
        matchControlsBar.addView(tacticBtn)
        matchControlsBar.addView(resetBtn)
    }

    private fun addInfoCard(textValue: String) {
        val tv = TextView(this).apply {
            text = textValue
            textSize = 14f
            setTextColor(Color.parseColor("#E2E8F0"))
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(20, 16, 20, 16)
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, 12) }
        panelContent.addView(tv, lp)
    }

    private fun addCardButton(label: String, onClick: () -> Unit) {
        val btn = Button(this).apply {
            text = label
            textSize = 14f
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#1E293B"))
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(24, 18, 24, 18)
            setOnClickListener { onClick() }
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, 12) }
        panelContent.addView(btn, lp)
    }

    override fun onResume() {
        super.onResume()
        handler.post(loopRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(loopRunnable)
    }
}
