package com.example.lab_2_flappy_vinh.ai

data class NeuralGenome(
    val inputToHidden: Array<FloatArray>,
    val hiddenBias: FloatArray,
    val hiddenToOutput: FloatArray,
    val outputBias: Float
) {
    companion object {
        // Tuned static genome inspired by NEAT-style feed-forward policy weights.
        fun defaultGenome(): NeuralGenome {
            return NeuralGenome(
                inputToHidden = arrayOf(
                    floatArrayOf(1.45f, -0.75f, -1.10f, 0.62f, -0.35f, 0.52f, 0.24f, -0.15f, -0.66f, 0.48f),
                    floatArrayOf(-1.12f, 0.92f, 0.74f, -0.46f, 0.36f, -0.44f, 0.21f, 0.52f, 0.29f, -0.18f),
                    floatArrayOf(0.62f, 1.05f, -0.42f, -0.70f, -0.86f, 0.38f, -0.57f, 0.48f, -0.12f, 0.20f),
                    floatArrayOf(-0.70f, -1.26f, 0.64f, 0.28f, 0.91f, -0.86f, 0.48f, -0.40f, 0.55f, -0.22f),
                    floatArrayOf(1.06f, 0.36f, 0.86f, -0.62f, -0.44f, 0.76f, -0.22f, 0.40f, -0.72f, 0.30f),
                    floatArrayOf(-0.58f, 0.70f, -0.92f, 1.12f, 0.18f, -0.48f, 0.66f, -0.74f, 0.40f, 0.68f)
                ),
                hiddenBias = floatArrayOf(0.28f, -0.14f, 0.24f, -0.10f, 0.12f, 0.08f),
                hiddenToOutput = floatArrayOf(1.04f, -0.92f, 0.68f, -0.76f, 0.86f, 0.72f),
                outputBias = -0.08f
            )
        }
    }
}

