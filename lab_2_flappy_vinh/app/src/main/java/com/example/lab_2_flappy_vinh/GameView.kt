package com.example.lab_2_flappy_vinh

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.example.lab_2_flappy_vinh.ai.AiGameSnapshot
import com.example.lab_2_flappy_vinh.ai.BirdAiController
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    enum class GameState {
        MENU,
        READY,
        PLAYING,
        PAUSED,
        GAME_OVER
    }

    interface GameListener {
        fun onScoreChanged(score: Int)
        fun onStateChanged(state: GameState, score: Int)
    }

    private data class PipePair(
        var x: Float,
        val gapTop: Float,
        val gapHeight: Float,
        var isPassed: Boolean = false
    )

    var gameListener: GameListener? = null

    private val birdRawBitmap = BitmapFactory.decodeResource(resources, R.drawable.bird_avatar)
    private val backgroundRawBitmap = BitmapFactory.decodeResource(resources, R.drawable.bg_game)
    private val pipeUpRawBitmap = BitmapFactory.decodeResource(resources, R.drawable.pipe_up)
    private val pipeDownRawBitmap = BitmapFactory.decodeResource(resources, R.drawable.pipe_down)

    private lateinit var birdBitmap: Bitmap
    private lateinit var backgroundBitmap: Bitmap
    private lateinit var pipeUpBitmap: Bitmap
    private lateinit var pipeDownBitmap: Bitmap

    private var pipeUpOpaqueBounds = Rect()
    private var pipeDownOpaqueBounds = Rect()

    private var gameState = GameState.MENU
    private var pausedFromState = GameState.PLAYING
    private var score = 0

    private var birdX = 0f
    private var birdY = 0f
    private var birdVelocity = 0f

    private var birdWidth = 0f
    private var birdHeight = 0f

    private var gravity = 0f
    private var jumpVelocity = 0f
    private var pipeSpeed = 0f

    private var pipeWidth = 0f
    private var minGapMargin = 0f
    private var pipeGap = 0f

    private val birdRect = RectF()
    private val topPipeRect = RectF()
    private val bottomPipeRect = RectF()
    private val destinationRect = Rect()
    private val birdDrawRect = RectF()

    private val birdFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val birdBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.BLACK
    }
    private val birdShaderMatrix = Matrix()
    private var birdShader: BitmapShader? = null

    private val pipes = mutableListOf<PipePair>()
    private var spawnTimer = 0f
    private val spawnIntervalSec = 1.6f

    private var aiEnabled = false
    private val aiController = BirdAiController()

    private val handler = Handler(Looper.getMainLooper())
    private var isLoopRunning = false
    private var lastFrameTimeMs = 0L

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!isLoopRunning) return

            val now = SystemClock.elapsedRealtime()
            val deltaSec = ((now - lastFrameTimeMs).coerceAtMost(40L) / 1000f).coerceAtLeast(0.001f)
            lastFrameTimeMs = now

            updateGame(deltaSec, now)
            invalidate()

            handler.postDelayed(this, 16L)
        }
    }

    init {
        isFocusable = true
        isClickable = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        if (w == 0 || h == 0) return

        backgroundBitmap = Bitmap.createScaledBitmap(backgroundRawBitmap, w, h, true)

        birdWidth = w * 0.12f
        birdHeight = birdWidth * birdRawBitmap.height / birdRawBitmap.width.toFloat()
        birdBitmap = Bitmap.createScaledBitmap(birdRawBitmap, birdWidth.toInt(), birdHeight.toInt(), true)
        birdShader = BitmapShader(birdBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        birdBorderPaint.strokeWidth = max(2f, w * 0.004f)

        pipeWidth = w * 0.22f
        pipeUpBitmap = Bitmap.createScaledBitmap(
            pipeUpRawBitmap,
            pipeWidth.toInt(),
            pipeUpRawBitmap.height,
            true
        )
        pipeDownBitmap = Bitmap.createScaledBitmap(
            pipeDownRawBitmap,
            pipeWidth.toInt(),
            pipeDownRawBitmap.height,
            true
        )
        pipeUpOpaqueBounds = calculateOpaqueBounds(pipeUpBitmap)
        pipeDownOpaqueBounds = calculateOpaqueBounds(pipeDownBitmap)

        gravity = h * 2.35f
        jumpVelocity = -h * 0.80f
        pipeSpeed = w * 0.42f

        pipeGap = (h * 0.32f).coerceIn(h * 0.28f, h * 0.36f)
        minGapMargin = h * 0.14f

        resetWorld(GameState.MENU)

        // Lifecycle callbacks can arrive before layout; start loop now that size is valid.
        resumeGameLoop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        resumeGameLoop()
    }

    override fun onDetachedFromWindow() {
        pauseGameLoop()
        super.onDetachedFromWindow()
    }

    fun resumeGameLoop() {
        if (isLoopRunning || width == 0 || height == 0) return
        isLoopRunning = true
        lastFrameTimeMs = SystemClock.elapsedRealtime()
        handler.post(frameRunnable)
    }

    fun pauseGameLoop() {
        isLoopRunning = false
        handler.removeCallbacks(frameRunnable)
    }

    fun setAiMode(enabled: Boolean) {
        aiEnabled = enabled
        if (enabled && gameState == GameState.READY) {
            beginRunFromReady(autoStart = true)
        }
    }

    fun startGameByTap() {
        when (gameState) {
            GameState.MENU, GameState.GAME_OVER -> {
                resetWorld(GameState.READY)
                beginRunFromReady(autoStart = aiEnabled)
                if (!aiEnabled) flap()
            }

            GameState.READY -> {
                beginRunFromReady(autoStart = aiEnabled)
                if (!aiEnabled) flap()
            }

            else -> Unit
        }
    }

    fun prepareGame() {
        resetWorld(GameState.READY)
    }

    fun pauseForSettings() {
        if (gameState == GameState.PLAYING || gameState == GameState.READY) {
            pausedFromState = gameState
            changeState(GameState.PAUSED)
        }
    }

    fun resumeFromSettings() {
        if (gameState == GameState.PAUSED) {
            changeState(pausedFromState)
            if (aiEnabled && pausedFromState == GameState.READY) {
                beginRunFromReady(autoStart = true)
            }
        }
    }

    fun quitToMenu() {
        resetWorld(GameState.MENU)
    }

    private fun resetWorld(targetState: GameState) {
        score = 0
        pipes.clear()
        spawnTimer = 0f
        aiController.reset()

        birdX = width * 0.22f
        birdY = (height - birdHeight) / 2f
        birdVelocity = 0f

        gameListener?.onScoreChanged(score)
        changeState(targetState)
    }

    private fun beginRunFromReady(autoStart: Boolean = false) {
        if (gameState != GameState.READY) return

        pipes.clear()
        pipes += createPipePair(width * 1.00f)
        pipes += createPipePair(width * 1.62f)
        spawnTimer = spawnIntervalSec * 0.45f

        changeState(GameState.PLAYING)

        if (autoStart || aiEnabled) {
            flap()
        }
    }

    private fun updateGame(deltaSec: Float, nowMs: Long) {
        if (gameState != GameState.PLAYING) return

        if (aiEnabled) {
            val nextPipe = pipes.firstOrNull { it.x + pipeWidth >= birdX - pipeWidth * 0.2f }
            if (nextPipe != null && aiController.shouldFlap(createAiSnapshot(nextPipe), nowMs)) {
                flap()
            }
        }

        birdVelocity += gravity * deltaSec
        birdY += birdVelocity * deltaSec

        spawnTimer += deltaSec
        while (spawnTimer >= spawnIntervalSec) {
            spawnTimer -= spawnIntervalSec
            pipes += createPipePair()
        }

        val iterator = pipes.iterator()
        while (iterator.hasNext()) {
            val pipe = iterator.next()
            pipe.x -= pipeSpeed * deltaSec

            if (!pipe.isPassed && pipe.x + pipeWidth < birdX) {
                pipe.isPassed = true
                score++
                gameListener?.onScoreChanged(score)
            }

            if (pipe.x + pipeWidth < 0f) {
                iterator.remove()
            }
        }

        if (birdY <= 0f || birdY + birdHeight >= height) {
            gameOver()
            return
        }

        val collisionRadius = min(birdWidth, birdHeight) * 0.42f
        val birdCenterX = birdX + birdWidth / 2f
        val birdCenterY = birdY + birdHeight / 2f
        birdRect.set(
            birdCenterX - collisionRadius,
            birdCenterY - collisionRadius,
            birdCenterX + collisionRadius,
            birdCenterY + collisionRadius
        )

        for (pipe in pipes) {
            mapOpaqueBounds(
                sourceOpaque = pipeDownOpaqueBounds,
                sourceBitmap = pipeDownBitmap,
                destLeft = pipe.x,
                destTop = 0f,
                destRight = pipe.x + pipeWidth,
                destBottom = pipe.gapTop,
                outRect = topPipeRect
            )

            mapOpaqueBounds(
                sourceOpaque = pipeUpOpaqueBounds,
                sourceBitmap = pipeUpBitmap,
                destLeft = pipe.x,
                destTop = pipe.gapTop + pipe.gapHeight,
                destRight = pipe.x + pipeWidth,
                destBottom = height.toFloat(),
                outRect = bottomPipeRect
            )

            if (circleIntersectsRect(birdCenterX, birdCenterY, collisionRadius, topPipeRect) ||
                circleIntersectsRect(birdCenterX, birdCenterY, collisionRadius, bottomPipeRect)
            ) {
                gameOver()
                return
            }
        }
    }

    private fun gameOver() {
        if (gameState == GameState.GAME_OVER) return
        changeState(GameState.GAME_OVER)
    }

    private fun createPipePair(startX: Float = width.toFloat()): PipePair {
        val available = max(1f, height - pipeGap - minGapMargin * 2f)
        val gapTop = minGapMargin + Random.nextFloat() * available
        return PipePair(
            x = startX,
            gapTop = gapTop,
            gapHeight = pipeGap
        )
    }

    private fun createAiSnapshot(nextPipe: PipePair): AiGameSnapshot {
        return AiGameSnapshot(
            birdX = birdX + birdWidth / 2f,
            birdCenterY = birdY + birdHeight / 2f,
            birdVelocity = birdVelocity,
            nextPipeX = nextPipe.x,
            nextGapTop = nextPipe.gapTop,
            nextGapBottom = nextPipe.gapTop + nextPipe.gapHeight,
            pipeSpeed = pipeSpeed,
            gravity = gravity,
            jumpVelocity = jumpVelocity,
            birdRadius = min(birdWidth, birdHeight) * 0.42f,
            pipeWidth = pipeWidth,
            screenWidth = width.toFloat(),
            screenHeight = height.toFloat()
        )
    }

    private fun flap() {
        birdVelocity = jumpVelocity
    }

    private fun changeState(newState: GameState) {
        if (gameState == newState) return
        gameState = newState
        gameListener?.onStateChanged(gameState, score)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (::backgroundBitmap.isInitialized) {
            canvas.drawBitmap(backgroundBitmap, 0f, 0f, null)
        }

        for (pipe in pipes) {
            destinationRect.set(
                pipe.x.toInt(),
                0,
                (pipe.x + pipeWidth).toInt(),
                pipe.gapTop.toInt()
            )
            canvas.drawBitmap(pipeDownBitmap, null, destinationRect, null)

            destinationRect.set(
                pipe.x.toInt(),
                (pipe.gapTop + pipe.gapHeight).toInt(),
                (pipe.x + pipeWidth).toInt(),
                height
            )
            canvas.drawBitmap(pipeUpBitmap, null, destinationRect, null)
        }

        drawCircularBird(canvas)
    }

    private fun drawCircularBird(canvas: Canvas) {
        if (!::birdBitmap.isInitialized) return

        birdDrawRect.set(birdX, birdY, birdX + birdWidth, birdY + birdHeight)
        val centerX = birdDrawRect.centerX()
        val centerY = birdDrawRect.centerY()
        val radius = min(birdWidth, birdHeight) / 2f
        val borderInset = birdBorderPaint.strokeWidth / 2f

        birdShader?.let { shader ->
            val scale = max(birdWidth / birdBitmap.width, birdHeight / birdBitmap.height)
            val dx = birdX + (birdWidth - birdBitmap.width * scale) / 2f
            val dy = birdY + (birdHeight - birdBitmap.height * scale) / 2f

            birdShaderMatrix.reset()
            birdShaderMatrix.setScale(scale, scale)
            birdShaderMatrix.postTranslate(dx, dy)
            shader.setLocalMatrix(birdShaderMatrix)
            birdFillPaint.shader = shader

            canvas.drawCircle(centerX, centerY, radius - borderInset, birdFillPaint)
            birdFillPaint.shader = null
        }

        canvas.drawCircle(centerX, centerY, radius - borderInset, birdBorderPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)

        performClick()

        if (gameState == GameState.MENU || gameState == GameState.READY) {
            startGameByTap()
            return true
        }

        if (gameState == GameState.PLAYING && !aiEnabled) {
            flap()
            return true
        }

        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun calculateOpaqueBounds(bitmap: Bitmap): Rect {
        var left = bitmap.width
        var top = bitmap.height
        var right = -1
        var bottom = -1

        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val alpha = Color.alpha(bitmap.getPixel(x, y))
                if (alpha > 10) {
                    left = min(left, x)
                    top = min(top, y)
                    right = max(right, x)
                    bottom = max(bottom, y)
                }
            }
        }

        if (right < left || bottom < top) {
            return Rect(0, 0, bitmap.width, bitmap.height)
        }
        return Rect(left, top, right + 1, bottom + 1)
    }

    private fun mapOpaqueBounds(
        sourceOpaque: Rect,
        sourceBitmap: Bitmap,
        destLeft: Float,
        destTop: Float,
        destRight: Float,
        destBottom: Float,
        outRect: RectF
    ) {
        val destWidth = destRight - destLeft
        val destHeight = destBottom - destTop

        val left = destLeft + destWidth * (sourceOpaque.left / sourceBitmap.width.toFloat())
        val right = destLeft + destWidth * (sourceOpaque.right / sourceBitmap.width.toFloat())
        val top = destTop + destHeight * (sourceOpaque.top / sourceBitmap.height.toFloat())
        val bottom = destTop + destHeight * (sourceOpaque.bottom / sourceBitmap.height.toFloat())

        outRect.set(left, top, right, bottom)
    }

    private fun circleIntersectsRect(cx: Float, cy: Float, r: Float, rect: RectF): Boolean {
        val nearestX = cx.coerceIn(rect.left, rect.right)
        val nearestY = cy.coerceIn(rect.top, rect.bottom)
        val dx = cx - nearestX
        val dy = cy - nearestY
        return dx * dx + dy * dy <= r * r
    }
}
