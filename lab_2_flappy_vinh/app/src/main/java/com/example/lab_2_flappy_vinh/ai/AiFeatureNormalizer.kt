package com.example.lab_2_flappy_vinh.ai

import kotlin.math.abs
import kotlin.math.max

object AiFeatureNormalizer {
    fun toInput(snapshot: AiGameSnapshot): FloatArray {
        val gapHeight = max(1f, snapshot.nextGapBottom - snapshot.nextGapTop)
        val gapCenter = (snapshot.nextGapTop + snapshot.nextGapBottom) / 2f
        val distanceToPipe = snapshot.nextPipeX - snapshot.birdX
        val timeToPipe = distanceToPipe / max(1f, snapshot.pipeSpeed)

        val velScale = max(1f, abs(snapshot.jumpVelocity))
        val normalizedDistance = clamp(distanceToPipe / max(1f, snapshot.screenWidth))
        val normalizedY = clamp(snapshot.birdCenterY / max(1f, snapshot.screenHeight))
        val normalizedVel = clamp(snapshot.birdVelocity / velScale)
        val deltaGapCenter = clamp((gapCenter - snapshot.birdCenterY) / max(1f, snapshot.screenHeight * 0.5f))
        val normalizedGapHeight = clamp(gapHeight / max(1f, snapshot.screenHeight))
        val normalizedTime = clamp(timeToPipe)
        val clearanceTop = clamp((snapshot.birdCenterY - snapshot.birdRadius - snapshot.nextGapTop) / gapHeight)
        val clearanceBottom = clamp((snapshot.nextGapBottom - (snapshot.birdCenterY + snapshot.birdRadius)) / gapHeight)
        val normalizedPipeWidth = clamp(snapshot.pipeWidth / max(1f, snapshot.screenWidth))

        return floatArrayOf(
            normalizedDistance,
            normalizedY,
            normalizedVel,
            deltaGapCenter,
            normalizedGapHeight,
            normalizedTime,
            clearanceTop,
            clearanceBottom,
            normalizedPipeWidth,
            1f
        )
    }

    private fun clamp(value: Float): Float = value.coerceIn(-1f, 1f)
}

