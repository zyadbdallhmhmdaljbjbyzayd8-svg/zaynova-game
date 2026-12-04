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
    private val onEventTriggered: (eventType: String, home: Int, away: Int, stamina: Int) -> Unit
) : View(context) {

    private val standsPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val crowdPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pitchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D8FFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val homePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0284C7") }
    private val awayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EA580C") }
    private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val ballBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }

    private var widthF = 1280f
    private var heightF = 720f

    private var playerX = 420f
    private var playerY = 360f
    private var mateX = 560f
    private var mateY = 230f
    private var oppX = 860f
    private var oppY = 360f

    private var ballX = 450f
    private var ballY = 360f
    private var ballVx = 0f
    private var ballVy = 0f

    private var stamina = 100f
    private var sprinting = false
    private var tactic = "balanced"
    private var stadiumId = "nova_arena"
    private var homeGoals = 0
    private var awayGoals = 0

    private var pointerDown = false
    private var targetX = 420f
    private var targetY = 360f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        widthF = max(640f, w.toFloat())
        heightF = max(360f, h.toFloat())
        resetPositions(keepScore = true)
    }

    fun applyKitColors(homeHex: String, accentHex: String) {
        homePaint.color = Color.parseColor(homeHex)
        linePaint.color = Color.parseColor(accentHex)
        postInvalidateOnAnimation()
    }

    fun setStadium(newStadiumId: String) {
        stadiumId = newStadiumId
        postInvalidateOnAnimation()
    }

    fun setTactic(newTactic: String) {
        tactic = newTactic
    }

    fun toggleSprint() {
        sprinting = !sprinting && stamina > 8f
    }

    fun triggerPass() {
        val dx = mateX - ballX
        val dy = mateY - ballY
        val dist = max(1f, hypot(dx, dy))
        ballVx = (dx / dist) * 19f
        ballVy = (dy / dist) * 19f
        playerX = mateX
        playerY = mateY
        onEventTriggered("pass", homeGoals, awayGoals, stamina.toInt())
    }

    fun triggerShot() {
        val goalX = widthF - 56f
        val goalY = heightF * 0.5f
        val dx = goalX - ballX
        val dy = goalY - ballY
        val dist = max(1f, hypot(dx, dy))
        ballVx = (dx / dist) * 28f
        ballVy = (dy / dist) * 28f
        onEventTriggered("shot", homeGoals, awayGoals, stamina.toInt())
    }

    fun resetMatch() {
        homeGoals = 0
        awayGoals = 0
        stamina = 100f
        resetPositions(keepScore = false)
        onEventTriggered("kickoff", homeGoals, awayGoals, stamina.toInt())
    }

    private fun resetPositions(keepScore: Boolean) {
        if (!keepScore) {
            homeGoals = 0
            awayGoals = 0
        }
        playerX = widthF * 0.35f
        playerY = heightF * 0.52f
        targetX = playerX
        targetY = playerY

        mateX = widthF * 0.46f
        mateY = heightF * 0.34f

        oppX = widthF * 0.68f
        oppY = heightF * 0.52f

        ballX = widthF * 0.5f
        ballY = heightF * 0.52f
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

        val topPitch = heightF * 0.16f
        val bottomPitch = heightF * 0.86f
        val leftPitch = 44f
        val rightPitch = widthF - 44f

        playerX = playerX.coerceIn(leftPitch, rightPitch)
        playerY = playerY.coerceIn(topPitch, bottomPitch)

        val chaseX = ballX - oppX
        val chaseY = ballY - oppY
        val chaseDist = max(1f, hypot(chaseX, chaseY))
        oppX += (chaseX / chaseDist) * 3.1f
        oppY += (chaseY / chaseDist) * 3.1f

        val pBallDx = ballX - playerX
        val pBallDy = ballY - playerY
        val pBallDist = hypot(pBallDx, pBallDy)
        if (pBallDist < 34f) {
            val push = if (sprinting) 9.5f else 6.2f
            val norm = max(1f, pBallDist)
            ballVx = (pBallDx / norm) * push
            ballVy = (pBallDy / norm) * push
        }

        ballX += ballVx
        ballY += ballVy
        ballVx *= friction
        ballVy *= friction

        if (ballY < topPitch + 8f) {
            ballY = topPitch + 8f
            ballVy = -ballVy * 0.8f
        } else if (ballY > bottomPitch - 8f) {
            ballY = bottomPitch - 8f
            ballVy = -ballVy * 0.8f
        }

        val goalTop = heightF * 0.40f
        val goalBottom = heightF * 0.64f
        if (ballX >= rightPitch - 8f && ballY in goalTop..goalBottom) {
            homeGoals++
            resetPositions(keepScore = true)
            onEventTriggered("goal", homeGoals, awayGoals, stamina.toInt())
        } else if (ballX <= leftPitch + 8f && ballY in goalTop..goalBottom) {
            awayGoals++
            resetPositions(keepScore = true)
            onEventTriggered("save", homeGoals, awayGoals, stamina.toInt())
        } else {
            ballX = ballX.coerceIn(leftPitch + 8f, rightPitch - 8f)
            if (ballX == leftPitch + 8f || ballX == rightPitch - 8f) ballVx = -ballVx * 0.7f
        }

        onEventTriggered("tick", homeGoals, awayGoals, stamina.toInt())
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // المدرجات العلوية والسفلية والجماهير
        standsPaint.color = if (stadiumId == "zayed_night_bowl") Color.parseColor("#0F172A") else Color.parseColor("#1E293B")
        canvas.drawRect(0f, 0f, widthF, heightF * 0.16f, standsPaint)
        canvas.drawRect(0f, heightF * 0.86f, widthF, heightF, standsPaint)

        val crowdColors = intArrayOf(
            Color.parseColor("#FACC15"),
            Color.parseColor("#38BDF8"),
            Color.parseColor("#F8FAFC"),
            Color.parseColor("#F97316")
        )
        var idx = 0
        var y = 12f
        while (y < heightF * 0.15f) {
            var x = 16f
            while (x < widthF - 16f) {
                crowdPaint.color = crowdColors[idx % crowdColors.size]
                canvas.drawCircle(x, y, 4.5f, crowdPaint)
                idx++
                x += 22f
            }
            y += 16f
        }

        // أرضية الملعب
        val pitchTop = heightF * 0.16f
        val pitchBottom = heightF * 0.86f
        val pitchH = pitchBottom - pitchTop
        val stripes = 10
        val stripeW = (widthF - 88f) / stripes
        for (i in 0 until stripes) {
            pitchPaint.color = if (i % 2 == 0) Color.parseColor("#14532D") else Color.parseColor("#166534")
            canvas.drawRect(44f + i * stripeW, pitchTop, 44f + (i + 1) * stripeW, pitchBottom, pitchPaint)
        }

        canvas.drawRect(44f, pitchTop, widthF - 44f, pitchBottom, linePaint)
        canvas.drawLine(widthF * 0.5f, pitchTop, widthF * 0.5f, pitchBottom, linePaint)
        canvas.drawCircle(widthF * 0.5f, pitchTop + pitchH * 0.5f, min(widthF, pitchH) * 0.16f, linePaint)

        // اللاعبون والكرة
        canvas.drawCircle(mateX, mateY, 17f, homePaint)
        canvas.drawCircle(oppX, oppY, 17f, awayPaint)
        canvas.drawCircle(playerX, playerY, 20f, homePaint)
        canvas.drawCircle(playerX, playerY, 20f, linePaint)

        canvas.drawCircle(ballX, ballY, 10f, ballPaint)
        canvas.drawCircle(ballX, ballY, 10f, ballBorder)
    }
}
