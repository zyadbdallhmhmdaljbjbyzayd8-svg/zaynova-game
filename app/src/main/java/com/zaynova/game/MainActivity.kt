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
import android.widget.FrameLayout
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
    private var clubName = "ZAYED NOVA ESPORTS"
    private var captain = "zaeyd11"
    private var inviteCode = "M-CALKMCPQAQD"
    private var currentSection = "الصفحة الرئيسية"
    private var inMatch = false

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (inMatch) {
                matchView.stepFrame()
            }
            handler.postDelayed(this, 16L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("zaynova_ui_prefs", Context.MODE_PRIVATE)
        val rawPack = assets.open("zaynova_pack.json").bufferedReader().use { it.readText() }
        pack = JSONObject(rawPack)

        gp = prefs.getInt("gp", pack.optInt("gp", 215000))
        coins = prefs.getInt("coins", pack.optInt("coins", 100))
        clubName = pack.optString("club", "ZAYED NOVA ESPORTS")
        captain = pack.optString("captain", "zaeyd11")
        inviteCode = pack.optString("invite_code", "M-CALKMCPQAQD")

        val friction = pack.optJSONObject("match_config")?.optDouble("ball_friction", 0.982)?.toFloat() ?: 0.982f

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#060A14"))
        }

        // الشريط العلوي: عملات + GP + هوية النادي
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0D1322"))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 12, 20, 12)
        }
        refreshTopBar()

        // التبويبات الرئيسية الأربعة
        val tabsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0A101D"))
            setPadding(12, 6, 12, 6)
        }
        val mainTabs = listOf("الصفحة الرئيسية", "متجر", "أكاديمية", "إضافات")
        for (tab in mainTabs) {
            val btn = Button(this).apply {
                text = tab
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setOnClickListener {
                    inMatch = false
                    matchControlsBar.visibility = View.GONE
                    renderSection(tab, prefs)
                }
            }
            tabsBar.addView(btn)
        }

        // منطقة المحتوى الوسطى
        val centerFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        matchView = MatchEngineView(this, friction) { home, away, stamina, tactic, goalScored ->
            if (goalScored) {
                gp += 500
                prefs.edit().putInt("gp", gp).apply()
                refreshTopBar()
            }
            if (inMatch) {
                guideText.text = "النتيجة: $home - $away | الطاقة: $stamina% | التكتيك: $tactic"
            }
        }.apply {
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

        // الشريط السفلي: زر العودة + دليل الوضع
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
                inMatch = false
                matchControlsBar.visibility = View.GONE
                renderSection("الصفحة الرئيسية", prefs)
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
        root.addView(tabsBar)
        root.addView(centerFrame)
        root.addView(bottomBar)

        setContentView(root)
        renderSection("الصفحة الرئيسية", prefs)
    }

    private fun refreshTopBar() {
        topBar.removeAllViews()
        val coinsTv = TextView(this).apply {
            text = "🪙 $coins"
            setTextColor(Color.parseColor("#FBBF24"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 28, 0)
        }
        val gpTv = TextView(this).apply {
            text = "Ⓖ $gp"
            setTextColor(Color.parseColor("#60A5FA"))
            textSize = 14f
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
        topBar.addView(clubTv)
    }

    private fun renderSection(section: String, prefs: android.content.SharedPreferences) {
        currentSection = section
        matchView.visibility = View.GONE
        panelScroll.visibility = View.VISIBLE
        panelContent.removeAllViews()
        refreshTopBar()
        guideText.text = "دليل الوضع — القسم الحالي: $section"

        when (section) {
            "الصفحة الرئيسية" -> {
                val cards = pack.optJSONArray("home_cards")
                for (i in 0 until (cards?.length() ?: 0)) {
                    val obj = cards?.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val title = obj.optString("title")
                    val subtitle = obj.optString("subtitle")
                    addCardButton("$title — $subtitle") {
                        if (id == "match") {
                            startMatchMode()
                        } else {
                            addCardButton("✅ تم فتح: $title ($clubName)") {}
                        }
                    }
                }
            }
            "متجر" -> {
                val items = pack.optJSONArray("store_items")
                for (i in 0 until (items?.length() ?: 0)) {
                    val label = items?.optString(i) ?: continue
                    addCardButton("شراء: $label") {
                        if (coins >= 30) {
                            coins -= 30
                            prefs.edit().putInt("coins", coins).apply()
                            refreshTopBar()
                            addCardButton("✅ تم الشراء بنجاح: $label") {}
                        } else {
                            addCardButton("⚠️ رصيد العملات غير كافٍ.") {}
                        }
                    }
                }
            }
            "أكاديمية" -> {
                val drills = pack.optJSONArray("academy_drills")
                for (i in 0 until (drills?.length() ?: 0)) {
                    val drill = drills?.optString(i) ?: continue
                    addCardButton("تدريب: $drill (+500 GP)") {
                        gp += 500
                        prefs.edit().putInt("gp", gp).apply()
                        refreshTopBar()
                        addCardButton("🎯 أتممت التدريب وحصلت على +500 GP") {}
                    }
                }
            }
            "إضافات" -> {
                val extras = listOf(
                    "معلومات المستخدم: $captain | الرمز: $inviteCode",
                    "إعدادات اللعبة: طقم أزرق وذهبي",
                    "الشؤون القانونية والخصوصية: مشروع مستقل ZayNova",
                    "الدعم والمساعدة: مجتمع ZayedNova",
                    "دعوة: شارك رمز النادي $inviteCode"
                )
                for (item in extras) {
                    addCardButton(item) {
                        if (item.startsWith("إعدادات اللعبة")) {
                            matchView.applyKitColors("#0284C7", "#FACC15")
                            addCardButton("✅ تم تحديث ألوان طقم النادي.") {}
                        }
                    }
                }
            }
        }
    }

    private fun startMatchMode() {
        inMatch = true
        panelScroll.visibility = View.GONE
        matchView.visibility = View.VISIBLE
        matchControlsBar.visibility = View.VISIBLE
        matchView.resetMatch()
        guideText.text = "المباراة جارية — تحكم باللمس أو الأزرار"
    }

    private fun setupMatchControls(prefs: android.content.SharedPreferences) {
        val passBtn = Button(this).apply { text = "تمرير"; setOnClickListener { matchView.triggerPass() } }
        val shootBtn = Button(this).apply { text = "تسديد"; setOnClickListener { matchView.triggerShot() } }
        val sprintBtn = Button(this).apply { text = "انطلاق"; setOnClickListener { matchView.toggleSprint() } }
        val tacticBtn = Button(this).apply {
            text = "تكتيك"
            setOnClickListener {
                val tactics = pack.optJSONArray("match_config")
                val list = listOf("متوازن", "هجوم", "دفاع")
                val nextIdx = (prefs.getInt("tactic_idx", 0) + 1) % list.size
                prefs.edit().putInt("tactic_idx", nextIdx).apply()
                matchView.setTactic(list[nextIdx])
                val _unused = tactics
            }
        }
        val resetBtn = Button(this).apply { text = "إعادة"; setOnClickListener { matchView.resetMatch() } }

        matchControlsBar.addView(passBtn)
        matchControlsBar.addView(shootBtn)
        matchControlsBar.addView(sprintBtn)
        matchControlsBar.addView(tacticBtn)
        matchControlsBar.addView(resetBtn)
    }

    private fun addCardButton(label: String, onClick: () -> Unit) {
        val btn = Button(this).apply {
            text = label
            textSize = 14f
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#111827"))
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(24, 20, 24, 20)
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
