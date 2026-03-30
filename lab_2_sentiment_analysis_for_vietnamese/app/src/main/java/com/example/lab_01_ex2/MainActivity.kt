package com.example.lab_01_ex2

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.lab_01_ex2.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {

    private lateinit var binding: ActivityMainBinding
    private val httpClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.analyzeButton.setOnClickListener {
            analyzeSentiment()
        }
    }

    private fun analyzeSentiment() {
        val inputText = binding.inputEditText.text.toString().trim()

        if (inputText.isEmpty()) {
            Toast.makeText(this, getString(R.string.empty_input_error), Toast.LENGTH_SHORT).show()
            return
        }

        if (isApiKeyMissing(BuildConfig.API_GROQ)) {
            Toast.makeText(this, getString(R.string.api_key_missing), Toast.LENGTH_LONG).show()
            return
        }

        binding.analyzeButton.isEnabled = false
        binding.analyzeButton.text = getString(R.string.analyzing_button)
        binding.resultTextView.text = getString(R.string.analysis_in_progress)

        lifecycleScope.launch {
            try {
                val responseText = withContext(Dispatchers.IO) {
                    requestSentimentFromGroq(inputText)
                }

                val sentimentResult = parseSentimentResult(responseText)
                updateUi(sentimentResult.sentiment, sentimentResult.score)
            } catch (exception: Exception) {
                binding.resultTextView.text = getString(
                    R.string.analysis_failed_with_reason,
                    exception.message?.ifBlank { getString(R.string.analysis_failed_unknown_reason) }
                        ?: getString(R.string.analysis_failed_unknown_reason)
                )
                updateUi(NEUTRAL, 0f)
            } finally {
                binding.analyzeButton.isEnabled = true
                binding.analyzeButton.text = getString(R.string.analyze_button)
            }
        }
    }

    private fun requestSentimentFromGroq(inputText: String): String {
        val requestJson = JSONObject()
            .put("model", GROQ_MODEL)
            .put("temperature", 0)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put(
                "messages",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "system")
                            .put("content", SYSTEM_INSTRUCTION)
                    )
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", "Text: $inputText")
                    )
            )

        val request = Request.Builder()
            .url(GROQ_API_URL)
            .addHeader("Authorization", "Bearer ${BuildConfig.API_GROQ}")
            .addHeader("Content-Type", "application/json")
            .post(requestJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Groq error ${response.code}: ${extractErrorMessage(body)}")
            }

            val root = JSONObject(body)
            val choices = root.optJSONArray("choices") ?: JSONArray()
            if (choices.length() == 0) {
                throw IllegalStateException("Groq response has no choices")
            }
            return choices.getJSONObject(0)
                .getJSONObject("message")
                .optString("content", "")
        }
    }

    private fun parseSentimentResult(rawText: String): SentimentResult {
        val payload = rawText.trim()
        if (payload.isEmpty()) {
            throw IllegalArgumentException("Empty response from Groq")
        }

        val jsonPayload = payload
            .replace("```json", "")
            .replace("```", "")
            .trim()
            .let { cleaned ->
                val start = cleaned.indexOf('{')
                val end = cleaned.lastIndexOf('}')
                if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
            }

        val jsonObject = JSONObject(jsonPayload)
        if (!jsonObject.has("sentiment") || !jsonObject.has("score")) {
            throw IllegalArgumentException("JSON must contain sentiment and score")
        }

        val sentiment = jsonObject.optString("sentiment", NEUTRAL).lowercase().let {
            when (it) {
                HAPPY, SAD, NEUTRAL -> it
                else -> NEUTRAL
            }
        }
        val score = jsonObject.optDouble("score", 0.0).toFloat().coerceIn(0f, 1f)

        return SentimentResult(sentiment = sentiment, score = score)
    }

    private fun extractErrorMessage(body: String): String {
        if (body.isBlank()) return "empty error body"
        return runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("").ifBlank { body }
    }

    private fun updateUi(sentiment: String, score: Float) {
        when (sentiment) {
            HAPPY -> applySentimentState(
                backgroundColorRes = R.color.sentiment_happy_bg,
                iconRes = R.drawable.ic_sentiment_happy,
                labelRes = R.string.sentiment_happy,
                score = score
            )

            SAD -> applySentimentState(
                backgroundColorRes = R.color.sentiment_sad_bg,
                iconRes = R.drawable.ic_sentiment_sad,
                labelRes = R.string.sentiment_sad,
                score = score
            )

            else -> applySentimentState(
                backgroundColorRes = R.color.sentiment_neutral_bg,
                iconRes = R.drawable.ic_sentiment_neutral,
                labelRes = R.string.sentiment_neutral,
                score = score
            )
        }
    }

    private fun applySentimentState(
        backgroundColorRes: Int,
        iconRes: Int,
        labelRes: Int,
        score: Float
    ) {
        binding.rootLayout.setBackgroundColor(ContextCompat.getColor(this, backgroundColorRes))
        binding.sentimentImageView.setImageResource(iconRes)
        binding.resultTextView.text = getString(R.string.result_format, getString(labelRes), score)
    }

    private fun isApiKeyMissing(apiKey: String): Boolean {
        val normalized = apiKey.trim()
        return normalized.isBlank() ||
            normalized.equals("YOUR_GROQ_API_KEY", ignoreCase = true) ||
            normalized.equals("CHANGE_ME", ignoreCase = true)
    }

    data class SentimentResult(
        val sentiment: String,
        val score: Float
    )

    companion object {
        private const val HAPPY = "happy"
        private const val SAD = "sad"
        private const val NEUTRAL = "neutral"
        private const val GROQ_MODEL = "llama-3.1-8b-instant"
        private const val GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private const val SYSTEM_INSTRUCTION =
            "Analyze the sentiment of this text and return only a JSON object with two keys: sentiment (values: happy, sad, or neutral) and score (a float from 0 to 1). Do not include markdown formatting or extra text."
    }
}