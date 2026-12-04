package com.zaynova.game

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var matchView: MatchEngineView
    private lateinit var hudText: TextView
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var langCode = "ar"
    private var stadiumIndex = 0
    private var kitIndex = 0
    private var formationIndex = 0
    private var lastSpokenEvent = ""

    private lateinit var pack: JSONObject

    private val loopRunnable = object : Runnable {
        override fun run() {
            matchView.stepFrame()
            handler.postDelayed(this, 16L)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            applyTtsLanguage()
        }
    }

    private fun applyTtsLanguage() {
        val engine = tts ?: return
        val locale = if (langCode == "en") Locale.US else Locale("ar")
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.getDefault()
        }
    }

    private fun speakEvent(eventType: String) {
        if (!ttsReady || eventType == "tick" || eventType == lastSpokenEvent) return
        lastSpokenEvent = eventType
        val linesObj = pack.optJSONObject("commentary")?.optJSONObject("lines")?.optJSONObject(langCode)
        val text = linesObj?.optString(eventType, "") ?: ""
        if (text.isNotEmpty()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "zaynova_commentary")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

        val prefs = getSharedPreferences("zaynova_local_cache", Context.MODE_PRIVATE)
        val rawPack = assets.open("zaynova_pack.json").bufferedReader().use { it.readText() }
        pack = JSONObject(rawPack)

        val club = pack.optString("club", "ZAYED NOVA ESPORTS")
        val code = pack.optString("invite_code", "M-CALKMCPQAQD")
        val friction = pack.optJSONObject("match_config")?.optDouble("ball_friction", 0.982)?.toFloat() ?: 0.982f

        langCode = prefs.getString("lang", pack.optJSONObject("commentary")?.optString("default_lang", "ar") ?: "ar") ?: "ar"
        stadiumIndex = prefs.getInt("stadium_idx", 0)
        kitIndex = prefs.getInt("kit_idx", 0)
        formationIndex = prefs.getInt("formation_idx", 0)

        val root = FrameLayout(this)

        hudText = TextView(this).apply {
            setBackgroundColor(Color.parseColor("#C8090D16"))
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(20, 10, 20, 10)
            text = "$club | $code | جاهز"
        }

        matchView = MatchEngineView(this, friction) { eventType, home, away, stamina ->
            val stadiums = pack.optJSONArray("stadiums")
            val stName = stadiums?.optJSONObject(stadiumIndex % maxOf(1, stadiums.length()))
                ?.optString(if (langCode == "en") "name_en" else "name_ar", "ZayNova Stadium") ?: "ZayNova Stadium"
            val formations = pack.optJSONArray("formations")
            val formName = formations?.optString(formationIndex % maxOf(1, formations.length()), "4-3-3") ?: "4-3-3"

            hudText.text = "$club | $stName | $formName | النتيجة: $home - $away | الطاقة: $stamina% | الصوت: ${langCode.uppercase()}"
            speakEvent(eventType)
        }

        syncVisualConfig(prefs)

        val scrollBar = HorizontalScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#D8090D16"))
        }

        val controlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8)
        }

        fun addBtn(label: String, action: () -> Unit) {
            val b = Button(this).apply {
                text = label
                textSize = 12f
                setOnClickListener { action() }
            }
            controlsBar.addView(b)
        }

        addBtn("تمرير") { matchView.triggerPass() }
        addBtn("تسديد") { matchView.triggerShot() }
        addBtn("انطلاق") { matchView.toggleSprint() }
        addBtn("تكتيك") {
            val presets = pack.optJSONObject("tactics")?.optJSONArray("presets")
            val nextIdx = ((prefs.getInt("tactic_idx", 0)) + 1) % maxOf(1, presets?.length() ?: 1)
            prefs.edit().putInt("tactic_idx", nextIdx).apply()
            matchView.setTactic(presets?.optString(nextIdx, "balanced") ?: "balanced")
        }
        addBtn("تشكيلة") {
            val formations = pack.optJSONArray("formations")
            formationIndex = (formationIndex + 1) % maxOf(1, formations?.length() ?: 1)
            prefs.edit().putInt("formation_idx", formationIndex).apply()
        }
        addBtn("زي/بدلة") {
            val kits = pack.optJSONArray("kits")
            kitIndex = (kitIndex + 1) % maxOf(1, kits?.length() ?: 1)
            prefs.edit().putInt("kit_idx", kitIndex).apply()
            syncVisualConfig(prefs)
        }
        addBtn("ملعب/مدرجات") {
            val stadiums = pack.optJSONArray("stadiums")
            stadiumIndex = (stadiumIndex + 1) % maxOf(1, stadiums?.length() ?: 1)
            prefs.edit().putInt("stadium_idx", stadiumIndex).apply()
            syncVisualConfig(prefs)
        }
        addBtn("عربي/EN صوت") {
            langCode = if (langCode == "ar") "en" else "ar"
            lastSpokenEvent = ""
            prefs.edit().putString("lang", langCode).apply()
            applyTtsLanguage()
            speakEvent("kickoff")
        }
        addBtn("إعادة") {
            lastSpokenEvent = ""
            matchView.resetMatch()
        }

        scrollBar.addView(controlsBar)

        val hudParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        )
        val barParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM
        )

        root.addView(matchView)
        root.addView(hudText, hudParams)
        root.addView(scrollBar, barParams)

        setContentView(root)
    }

    private fun syncVisualConfig(prefs: android.content.SharedPreferences) {
        val kits = pack.optJSONArray("kits")
        val kitObj = kits?.optJSONObject(kitIndex % maxOf(1, kits.length()))
        val homeHex = kitObj?.optString("home_color", "#0284C7") ?: "#0284C7"
        val accentHex = kitObj?.optString("accent_color", "#FACC15") ?: "#FACC15"
        matchView.applyKitColors(homeHex, accentHex)

        val stadiums = pack.optJSONArray("stadiums")
        val stObj = stadiums?.optJSONObject(stadiumIndex % maxOf(1, stadiums.length()))
        matchView.setStadium(stObj?.optString("id", "nova_arena") ?: "nova_arena")

        val presets = pack.optJSONObject("tactics")?.optJSONArray("presets")
        val tac = presets?.optString((prefs.getInt("tactic_idx", 0)) % maxOf(1, presets.length()), "balanced") ?: "balanced"
        matchView.setTactic(tac)
    }

    override fun onResume() {
        super.onResume()
        handler.post(loopRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(loopRunnable)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
