package com.example.lab_2_flappy_vinh.ai

import kotlin.math.exp
import kotlin.math.tanh

class FeedForwardPolicy(
    private val genome: NeuralGenome
) {
    fun evaluate(snapshot: AiGameSnapshot): Float {
        val input = AiFeatureNormalizer.toInput(snapshot)
        val hidden = FloatArray(genome.hiddenBias.size)

        for (h in hidden.indices) {
            var sum = genome.hiddenBias[h]
            val weights = genome.inputToHidden[h]
            for (i in input.indices) {
                sum += input[i] * weights[i]
            }
            hidden[h] = tanh(sum)
        }

        var output = genome.outputBias
        for (h in hidden.indices) {
            output += hidden[h] * genome.hiddenToOutput[h]
        }

        return sigmoid(output)
    }

    private fun sigmoid(x: Float): Float {
        return (1f / (1f + exp(-x)))
    }
}

