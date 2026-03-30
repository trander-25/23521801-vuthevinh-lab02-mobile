package com.example.lab_2_flappy_vinh.ai

data class AiGameSnapshot(
    val birdX: Float,
    val birdCenterY: Float,
    val birdVelocity: Float,
    val nextPipeX: Float,
    val nextGapTop: Float,
    val nextGapBottom: Float,
    val pipeSpeed: Float,
    val gravity: Float,
    val jumpVelocity: Float,
    val birdRadius: Float,
    val pipeWidth: Float,
    val screenWidth: Float,
    val screenHeight: Float
)
