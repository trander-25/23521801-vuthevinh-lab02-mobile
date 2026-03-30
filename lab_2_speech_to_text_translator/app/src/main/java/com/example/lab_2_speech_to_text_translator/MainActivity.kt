package com.example.lab_2_speech_to_text_translator

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.Html
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class MainActivity : AppCompatActivity() {

    private lateinit var spinnerSourceLanguage: Spinner
    private lateinit var spinnerTargetLanguage: Spinner
    private lateinit var btnToggleRecording: MaterialButton
    private lateinit var tvStatus: TextView
    private lateinit var tvOriginalText: TextView
    private lateinit var tvTranslatedText: TextView

    private lateinit var audioPermissionLauncher: ActivityResultLauncher<String>
    private var speechRecognizer: SpeechRecognizer? = null

    private var isListening = false
    private var selectedSourceLanguageCode = AUTO_LANGUAGE_CODE
    private var selectedTargetLanguageCode = "en"

    private var lastFinalText = ""
    private var translateJob: Job? = null

    private val baseLanguages = listOf(
        LanguageOption(R.string.language_english, "en"),
        LanguageOption(R.string.language_vietnamese, "vi"),
        LanguageOption(R.string.language_korean, "ko"),
        LanguageOption(R.string.language_japanese, "ja")
    )

    private val sourceLanguages by lazy {
        listOf(LanguageOption(R.string.language_auto_detect, AUTO_LANGUAGE_CODE)) + baseLanguages
    }

    private val targetLanguages by lazy {
        baseLanguages
    }

    private val retrofitClient: Retrofit by lazy {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json,text/plain,*/*")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                    .build()
                chain.proceed(request)
            }
            .build()

        Retrofit.Builder()
            .baseUrl("https://translate.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val freeGoogleTranslateApi: FreeGoogleTranslateApi by lazy {
        retrofitClient.create(FreeGoogleTranslateApi::class.java)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupPermissionLauncher()
        setupSourceLanguageSpinner()
        setupTargetLanguageSpinner()
        setupSpeechRecognizer()
        setupRecordButton()
    }

    private fun bindViews() {
        spinnerSourceLanguage = findViewById(R.id.spinnerSourceLanguage)
        spinnerTargetLanguage = findViewById(R.id.spinnerTargetLanguage)
        btnToggleRecording = findViewById(R.id.btnToggleRecording)
        tvStatus = findViewById(R.id.tvStatus)
        tvOriginalText = findViewById(R.id.tvOriginalText)
        tvTranslatedText = findViewById(R.id.tvTranslatedText)
    }

    private fun setupPermissionLauncher() {
        audioPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                startListening()
            } else {
                tvStatus.text = getString(R.string.status_permission_denied)
            }
        }
    }

    private fun setupSourceLanguageSpinner() {
        spinnerSourceLanguage.adapter = createLanguageAdapter(sourceLanguages)
        spinnerSourceLanguage.setSelection(0)

        spinnerSourceLanguage.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedSourceLanguageCode = sourceLanguages[position].code
                if (lastFinalText.isNotBlank()) {
                    translateText(lastFinalText)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedSourceLanguageCode = AUTO_LANGUAGE_CODE
            }
        }
    }

    private fun setupTargetLanguageSpinner() {
        spinnerTargetLanguage.adapter = createLanguageAdapter(targetLanguages)

        val defaultTargetPosition = targetLanguages.indexOfFirst { it.code == "en" }.coerceAtLeast(0)
        spinnerTargetLanguage.setSelection(defaultTargetPosition)

        spinnerTargetLanguage.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedTargetLanguageCode = targetLanguages[position].code
                if (lastFinalText.isNotBlank()) {
                    translateText(lastFinalText)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedTargetLanguageCode = targetLanguages.first().code
            }
        }
    }

    private fun createLanguageAdapter(options: List<LanguageOption>): ArrayAdapter<String> {
        val names = options.map { getString(it.displayNameRes) }
        return ArrayAdapter(this, android.R.layout.simple_spinner_item, names).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
    }

    private fun setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tvStatus.text = getString(R.string.status_not_available)
            btnToggleRecording.isEnabled = false
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    tvStatus.text = getString(R.string.status_listening)
                }

                override fun onBeginningOfSpeech() {
                    tvStatus.text = getString(R.string.status_voice_detected)
                }

                override fun onRmsChanged(rmsdB: Float) = Unit

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    tvStatus.text = getString(R.string.status_processing)
                }

                override fun onError(error: Int) {
                    isListening = false
                    updateRecordButtonUi()
                    tvStatus.text = getErrorMessage(error)
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    updateRecordButtonUi()

                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()

                    if (text.isBlank()) {
                        tvStatus.text = getString(R.string.status_done)
                        tvOriginalText.text = getString(R.string.text_empty)
                        tvTranslatedText.text = getString(R.string.text_translation_placeholder)
                        return
                    }

                    lastFinalText = text
                    tvOriginalText.text = text
                    translateText(text)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partialText = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()

                    if (partialText.isNotBlank()) {
                        tvOriginalText.text = partialText
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
    }

    private fun setupRecordButton() {
        updateRecordButtonUi()
        btnToggleRecording.setOnClickListener {
            if (isListening) {
                stopListening()
            } else {
                requestAudioPermissionAndStart()
            }
        }
    }

    private fun requestAudioPermissionAndStart() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            startListening()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        if (isListening || speechRecognizer == null) return

        isListening = true
        tvStatus.text = getString(R.string.status_starting)
        tvOriginalText.text = getString(R.string.text_original_placeholder)
        tvTranslatedText.text = getString(R.string.text_translation_placeholder)
        updateRecordButtonUi()

        speechRecognizer?.startListening(createRecognizerIntent())
    }

    private fun stopListening() {
        if (!isListening) return

        isListening = false
        speechRecognizer?.stopListening()
        tvStatus.text = getString(R.string.status_stopped)
        updateRecordButtonUi()
    }

    private fun updateRecordButtonUi() {
        if (isListening) {
            btnToggleRecording.text = getString(R.string.action_stop_listening)
            btnToggleRecording.setIconResource(android.R.drawable.ic_media_pause)
            btnToggleRecording.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
        } else {
            btnToggleRecording.text = getString(R.string.action_start_listening)
            btnToggleRecording.setIconResource(android.R.drawable.ic_btn_speak_now)
            btnToggleRecording.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
        }
    }

    private fun translateText(originalText: String) {
        translateJob?.cancel()

        translateJob = lifecycleScope.launch {
            tvStatus.text = getString(R.string.status_translating)
            tvTranslatedText.text = getString(R.string.text_translating)

            val result = try {
                withContext(Dispatchers.IO) {
                    tryTranslateWithGoogleFree(
                        text = originalText,
                        source = selectedSourceLanguageCode,
                        target = selectedTargetLanguageCode
                    )
                }
            } catch (_: CancellationException) {
                return@launch
            }

            if (result.translatedText == null) {
                tvStatus.text = getString(R.string.status_translation_failed)
                val reason = result.errorMessage?.takeIf { it.isNotBlank() } ?: "Unknown translation error"
                tvTranslatedText.text = getString(R.string.error_translation_failed_with_reason, reason)
            } else {
                tvStatus.text = getString(R.string.status_done)
                tvTranslatedText.text = result.translatedText
            }
        }
    }

    private suspend fun tryTranslateWithGoogleFree(text: String, source: String, target: String): TranslationResult {
        if (source != AUTO_LANGUAGE_CODE && source == target) {
            return TranslationResult(translatedText = text)
        }

        return try {
            val response = freeGoogleTranslateApi.translate(
                client = "gtx",
                source = source,
                target = target,
                q = text
            )

            if (!response.isSuccessful) {
                val reason = when (response.code()) {
                    403 -> "Google free endpoint blocked request (HTTP 403)"
                    429 -> "Google free endpoint rate limited (HTTP 429)"
                    else -> "Google free HTTP ${response.code()}: ${response.errorBodyAsText()}"
                }
                TranslationResult(errorMessage = reason)
            } else {
                val payload = response.body()
                val translated = parseTranslatedText(payload)
                    ?.let { decodeHtmlText(it) }

                if (translated.isNullOrBlank()) {
                    val payloadSnippet = payload?.replace("\n", " ")?.take(180).orEmpty()
                    TranslationResult(errorMessage = "Google free parse failed. Payload: $payloadSnippet")
                } else {
                    TranslationResult(translatedText = translated)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google free translation request failed", e)
            TranslationResult(errorMessage = mapTranslateException(e))
        }
    }

    private fun parseTranslatedText(payload: String?): String? {
        val raw = payload?.trim().orEmpty()
        if (raw.isBlank()) return null

        val cleaned = raw.removePrefix(")]}'").trimStart()
        val parsed = runCatching { JsonParser.parseString(cleaned) }.getOrNull() ?: return null
        if (!parsed.isJsonArray) return null

        val rootArray = parsed.asJsonArray
        if (rootArray.size() == 0 || !rootArray[0].isJsonArray) return null

        val sentenceParts = rootArray[0].asJsonArray
        val translated = buildString {
            for (part in sentenceParts) {
                if (!part.isJsonArray) continue
                val values = part.asJsonArray
                if (values.size() == 0 || values[0].isJsonNull) continue
                append(values[0].asString)
            }
        }

        return translated.ifBlank { null }
    }

    private fun decodeHtmlText(value: String): String {
        return Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString()
    }

    private fun createRecognizerIntent(): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)

            if (selectedSourceLanguageCode != AUTO_LANGUAGE_CODE) {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedSourceLanguageCode)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedSourceLanguageCode)
            }
        }
    }

    private fun getErrorMessage(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO -> getString(R.string.error_audio)
            SpeechRecognizer.ERROR_CLIENT -> getString(R.string.error_client)
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> getString(R.string.error_permission)
            SpeechRecognizer.ERROR_NETWORK -> getString(R.string.error_network)
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> getString(R.string.error_network_timeout)
            SpeechRecognizer.ERROR_NO_MATCH -> getString(R.string.error_no_match)
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> getString(R.string.error_busy)
            SpeechRecognizer.ERROR_SERVER -> getString(R.string.error_server)
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> getString(R.string.error_speech_timeout)
            else -> getString(R.string.error_unknown, error)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        translateJob?.cancel()
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val AUTO_LANGUAGE_CODE = "auto"
    }
}

private fun mapTranslateException(e: Exception): String {
    return when (e) {
        is UnknownHostException -> "No internet or DNS issue (UnknownHostException)"
        is SocketTimeoutException -> "Translation request timed out"
        is SSLException -> "SSL/TLS handshake failed"
        is IOException -> "Network I/O error: ${e.javaClass.simpleName}"
        else -> "Google free exception: ${e.javaClass.simpleName}"
    }
}

private data class LanguageOption(
    @field:StringRes val displayNameRes: Int,
    val code: String
)

private interface FreeGoogleTranslateApi {
    @GET("translate_a/single")
    suspend fun translate(
        @Query("client") client: String,
        @Query("sl") source: String,
        @Query("tl") target: String,
        @Query("dt") dt: String = "t",
        @Query("q") q: String
    ): Response<String>
}

private fun <T> Response<T>.errorBodyAsText(): String {
    return runCatching { errorBody()?.string().orEmpty().take(200) }
        .getOrDefault("")
        .ifBlank { "No error body" }
}

private data class TranslationResult(
    val translatedText: String? = null,
    val errorMessage: String? = null
)
