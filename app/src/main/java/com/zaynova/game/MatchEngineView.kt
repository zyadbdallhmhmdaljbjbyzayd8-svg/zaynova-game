package com.zaynova.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class MatchEngineView(
    context: Context,
    private val friction: Float = 0.982f,
    private val onScoreChanged: (home: Int, away: Int, stamina: Int, tactic: String) -> Unit
) : View(context) {

    private val pitchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CCFFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val homePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#38BDF8") }
    private val awayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F97316") }
    private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val ballBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }

    private var widthF = 1280f
    private var heightF = 720f

    // اللاعب المتحكم به وزميل ومنافس
    private var playerX = 420f
    private var playerY = 360f
    private var mateX = 560f
    private var mateY = 230f
    private var oppX = 860f
    private var oppY = 360f

    // الكرة وسرعتها
    private var ballX = 450f
    private var ballY = 360f
    private var ballVx = 0f
    private var ballVy = 0f

    private var stamina = 100f
    private var sprinting = false
    private var tactic = "balanced"
    private var homeGoals = 0
    private var awayGoals = 0

    // تحكم اللمس المباشر في الملعب
    private var pointerDown = false
    private var targetX = 420f
    private var targetY = 360f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        widthF = max(600f, w.toFloat())
        heightF = max(360f, h.toFloat())
        resetPositions(keepScore = true)
    }

    fun setTactic(newTactic: String) {
        tactic = newTactic
        notifyHud()
    }

    fun toggleSprint() {
        sprinting = !sprinting && stamina > 8f
        notifyHud()
    }

    fun triggerPass() {
        val dx = mateX - ballX
        val dy = mateY - ballY
        val dist = max(1f, hypot(dx, dy))
        val power = 18f
        ballVx = (dx / dist) * power
        ballVy = (dy / dist) * power
        playerX = mateX
        playerY = mateY
    }

    fun triggerShot() {
        val goalX = widthF - 48f
        val goalY = heightF * 0.5f
        val dx = goalX - ballX
        val dy = goalY - ballY
        val dist = max(1f, hypot(dx, dy))
        val power = 26f
        ballVx = (dx / dist) * power
        ballVy = (dy / dist) * power
    }

    fun resetMatch() {
        homeGoals = 0
        awayGoals = 0
        stamina = 100f
        resetPositions(keepScore = false)
        notifyHud()
    }

    private fun resetPositions(keepScore: Boolean) {
        if (!keepScore) {
            homeGoals = 0
            awayGoals = 0
        }
        playerX = widthF * 0.35f
        playerY = heightF * 0.5f
        targetX = playerX
        targetY = playerY

        mateX = widthF * 0.45f
        mateY = heightF * 0.30f

        oppX = widthF * 0.68f
        oppY = heightF * 0.5f

        ballX = widthF * 0.5f
        ballY = heightF * 0.5f
        ballVx = 0f
        ballVy = 0f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                pointerDown = true
                targetX = event.x
                targetY = event.y
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pointerDown = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    fun stepFrame() {
        val speedFactor = when (tactic) {
            "high_press" -> 1.15f
            "counter_attack" -> 1.2f
            else -> 1.0f
        }
        val moveSpeed = (if (sprinting && stamina > 1f) 9.5f else 5.8f) * speedFactor

        if (sprinting) {
            stamina = max(0f, stamina - 1.2f)
            if (stamina <= 1f) sprinting = false
        } else {
            stamina = min(100f, stamina + 0.65f)
        }

        if (pointerDown) {
            val dx = targetX - playerX
            val dy = targetY - playerY
            val d = hypot(dx, dy)
            if (d > 4f) {
                playerX += (dx / d) * min(moveSpeed, d)
                playerY += (dy / d) * min(moveSpeed, d)
            }
        }

        playerX = playerX.coerceIn(36f, widthF - 36f)
        playerY = playerY.coerceIn(36f, heightF - 36f)

        // حركة ذكاء اصطناعي خفيفة للمنافس
        val chaseX = ballX - oppX
        val chaseY = ballY - oppY
        val chaseDist = max(1f, hypot(chaseX, chaseY))
        oppX += (chaseX / chaseDist) * 3.2f
        oppY += (chaseY / chaseDist) * 3.2f

        // مراوغة/دفع الكرة عند اقتراب اللاعب
        val pBallDx = ballX - playerX
        val pBallDy = ballY - playerY
        val pBallDist = hypot(pBallDx, pBallDy)
        if (pBallDist < 34f) {
            val push = if (sprinting) 9.5f else 6.2f
            val norm = max(1f, pBallDist)
            ballVx = (pBallDx / norm) * push
            ballVy = (pBallDy / norm) * push
        }

        // حركة الكرة والاحتكاك
        ballX += ballVx
        ballY += ballVy
        ballVx *= friction
        ballVy *= friction

        // ارتداد من الحواف العلوية والسفلية
        if (ballY < 32f) {
            ballY = 32f
            ballVy = -ballVy * 0.8f
        } else if (ballY > heightF - 32f) {
            ballY = heightF - 32f
            ballVy = -ballVy * 0.8f
        }

        // فحص الأهداف
        val goalTop = heightF * 0.36f
        val goalBottom = heightF * 0.64f
        if (ballX >= widthF - 36f && ballY in goalTop..goalBottom) {
            homeGoals++
            resetPositions(keepScore = true)
            notifyHud()
        } else if (ballX <= 36f && ballY in goalTop..goalBottom) {
            awayGoals++
            resetPositions(keepScore = true)
            notifyHud()
        } else {
            ballX = ballX.coerceIn(32f, widthF - 32f)
            if (ballX == 32f || ballX == widthF - 32f) ballVx = -ballVx * 0.7f
        }

        notifyHud()
        postInvalidateOnAnimation()
    }

    private fun notifyHud() {
        onScoreChanged(homeGoals, awayGoals, stamina.toInt(), tactic)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // أشرطة عشب الملعب
        val stripes = 10
        val stripeW = widthF / stripes
        for (i in 0 until stripes) {
            pitchPaint.color = if (i % 2 == 0) Color.parseColor("#14532D") else Color.parseColor("#166534")
            canvas.drawRect(i * stripeW, 0f, (i + 1) * stripeW, heightF, pitchPaint)
        }

        // خطوط الملعب ومنطقة الجزاء ودائرة المنتصف
        val margin = 28f
        canvas.drawRect(margin, margin, widthF - margin, heightF - margin, linePaint)
        canvas.drawLine(widthF * 0.5f, margin, widthF * 0.5f, heightF - margin, linePaint)
        canvas.drawCircle(widthF * 0.5f, heightF * 0.5f, min(widthF, heightF) * 0.14f, linePaint)

        val penW = widthF * 0.14f
        val penH = heightF * 0.46f
        canvas.drawRect(RectF(margin, (heightF - penH) * 0.5f, margin + penW, (heightF + penH) * 0.5f), linePaint)
        canvas.drawRect(RectF(widthF - margin - penW, (heightF - penH) * 0.5f, widthF - margin, (heightF + penH) * 0.5f), linePaint)

        // رسم اللاعبين والكرة
        canvas.drawCircle(mateX, mateY, 18f, homePaint)
        canvas.drawCircle(oppX, oppY, 18f, awayPaint)
        canvas.drawCircle(playerX, playerY, 20f, homePaint)
        canvas.drawCircle(playerX, playerY, 20f, linePaint)

        canvas.drawCircle(ballX, ballY, 10f, ballPaint)
        canvas.drawCircle(ballX, ballY, 10f, ballBorder)
    }
}
