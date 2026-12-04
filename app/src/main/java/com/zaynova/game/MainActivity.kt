package com.zaynova.game

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var matchView: MatchEngineView
    private lateinit var hudText: TextView

    private val loopRunnable = object : Runnable {
        override fun run() {
            matchView.stepFrame()
            handler.postDelayed(this, 16L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("zaynova_local_cache", Context.MODE_PRIVATE)
        val rawPack = assets.open("zaynova_pack.json").bufferedReader().use { it.readText() }
        val pack = JSONObject(rawPack)

        val club = pack.optString("club", "ZAYED NOVA ESPORTS")
        val code = pack.optString("invite_code", "M-CALKMCPQAQD")
        val captain = pack.optString("captain", "zaeyd11")
        val friction = pack.optJSONObject("match_config")?.optDouble("ball_friction", 0.982)?.toFloat() ?: 0.982f
        val savedTactic = prefs.getString("tactic", "balanced") ?: "balanced"

        val root = FrameLayout(this)

        hudText = TextView(this).apply {
            setBackgroundColor(Color.parseColor("#B3090D16"))
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(24, 14, 24, 14)
            text = "$club ($captain | $code) — جاهز"
        }

        matchView = MatchEngineView(this, friction) { home, away, stamina, tactic ->
            prefs.edit().putString("tactic", tactic).apply()
            hudText.text = "$club | النتيجة: $home - $away | الطاقة: $stamina% | التكتيك: $tactic"
        }.apply {
            setTactic(savedTactic)
        }

        val controlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#CC090D16"))
            setPadding(16, 10, 16, 10)
        }

        val passBtn = Button(this).apply {
            text = "تمرير"
            setOnClickListener { matchView.triggerPass() }
        }
        val shootBtn = Button(this).apply {
            text = "تسديد"
            setOnClickListener { matchView.triggerShot() }
        }
        val sprintBtn = Button(this).apply {
            text = "انطلاق"
            setOnClickListener { matchView.toggleSprint() }
        }
        val tacticBtn = Button(this).apply {
            text = "تكتيك"
            setOnClickListener {
                val next = when (prefs.getString("tactic", "balanced")) {
                    "balanced" -> "high_press"
                    "high_press" -> "counter_attack"
                    else -> "balanced"
                }
                matchView.setTactic(next)
            }
        }
        val resetBtn = Button(this).apply {
            text = "إعادة"
            setOnClickListener { matchView.resetMatch() }
        }

        controlsBar.addView(passBtn)
        controlsBar.addView(shootBtn)
        controlsBar.addView(sprintBtn)
        controlsBar.addView(tacticBtn)
        controlsBar.addView(resetBtn)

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
        root.addView(controlsBar, barParams)

        setContentView(root)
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
