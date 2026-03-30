package com.example.lab_2_flappy_vinh.ai

import kotlin.math.abs
import kotlin.math.max

class BirdAiController {
    private var lastFlapMs = 0L
    private var flapArmed = false

    private val policy = FeedForwardPolicy(NeuralGenome.defaultGenome())

    fun reset() {
        lastFlapMs = 0L
        flapArmed = false
    }

    fun shouldFlap(snapshot: AiGameSnapshot, nowMs: Long): Boolean {
        val gapHeight = max(1f, snapshot.nextGapBottom - snapshot.nextGapTop)
        val gapCenter = (snapshot.nextGapTop + snapshot.nextGapBottom) / 2f
        val distanceX = max(1f, snapshot.nextPipeX - snapshot.birdX)
        val timeToPipe = (distanceX / snapshot.pipeSpeed).coerceIn(0.08f, 0.72f)

        val upperSafe = snapshot.nextGapTop + gapHeight * 0.20f
        val lowerSafe = snapshot.nextGapBottom - gapHeight * 0.20f

        val nearBottom = snapshot.birdCenterY + snapshot.birdRadius > lowerSafe
        val fallingFast = snapshot.birdVelocity > -snapshot.gravity * 0.08f
        if (nearBottom && fallingFast && nowMs - lastFlapMs >= AiConfig.emergencyCooldownMs) {
            lastFlapMs = nowMs
            return true
        }

        if (snapshot.birdCenterY - snapshot.birdRadius < upperSafe && snapshot.birdVelocity < 0f) {
            flapArmed = false
            return false
        }

        val rawOutput = policy.evaluate(snapshot)
        flapArmed = if (flapArmed) {
            rawOutput >= AiConfig.thresholdOff
        } else {
            rawOutput >= AiConfig.thresholdOn
        }

        if (!flapArmed) return false
        if (nowMs - lastFlapMs < AiConfig.flapCooldownMs) return false

        val targetY = gapCenter + gapHeight * 0.05f
        val predictedNoFlap = predictY(snapshot.birdCenterY, snapshot.birdVelocity, snapshot.gravity, timeToPipe)
        val predictedFlap = predictY(snapshot.birdCenterY, snapshot.jumpVelocity, snapshot.gravity, timeToPipe)

        val noFlapError = abs(predictedNoFlap - targetY)
        val flapError = abs(predictedFlap - targetY)

        if (flapError + gapHeight * 0.04f >= noFlapError) {
            return false
        }

        lastFlapMs = nowMs
        return true
    }

    private fun predictY(y: Float, velocity: Float, gravity: Float, time: Float): Float {
        return y + velocity * time + 0.5f * gravity * time * time
    }
}
