package com.hybridvoicetotext.repository

import android.content.Context
import android.speech.SpeechRecognizer
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.hybridvoicetotext.network.ApiClient
import com.hybridvoicetotext.network.AudioData
import com.hybridvoicetotext.network.RecognitionConfig
import com.hybridvoicetotext.network.SpeechRecognitionRequest
import com.hybridvoicetotext.network.TranslateTextRequestV2
import com.hybridvoicetotext.util.AudioUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Repository for handling hybrid speech recognition and translation
 * 
 * Implements:
 * - Local SpeechRecognizer (primary)
 * - Google Cloud Speech-to-Text (fallback when confidence < 0.60)
 * - ML Kit Translation (primary, on-device)
 * - Google Cloud Translation (fallback)
 */
class SpeechRepository(private val context: Context) {
    
    private val speechRecognizer: SpeechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
    private val cloudSpeechApi = ApiClient.speechApi
    private val cloudTranslateApi = ApiClient.translateApi
    
    // Confidence threshold for cloud fallback
    private val confidenceThreshold = 0.60f
    
    // ML Kit translators cache
    private val mlKitTranslators = mutableMapOf<String, Translator>()
    
    /**
     * Language code mapping for ML Kit
     * TODO: Customize language list as needed
     */
    private val supportedLanguages = mapOf(
        "es" to TranslateLanguage.SPANISH,
        "fr" to TranslateLanguage.FRENCH,
        "de" to TranslateLanguage.GERMAN,
        "hi" to TranslateLanguage.HINDI,
        "ar" to TranslateLanguage.ARABIC,
        "ko" to TranslateLanguage.KOREAN,
        "ja" to TranslateLanguage.JAPANESE,
        "zh" to TranslateLanguage.CHINESE,
        "pt" to TranslateLanguage.PORTUGUESE,
        "ru" to TranslateLanguage.RUSSIAN,
        "it" to TranslateLanguage.ITALIAN,
        "tr" to TranslateLanguage.TURKISH,
        "pl" to TranslateLanguage.POLISH,
        "nl" to TranslateLanguage.DUTCH,
        "sv" to TranslateLanguage.SWEDISH,
        "id" to TranslateLanguage.INDONESIAN,
        "vi" to TranslateLanguage.VIETNAMESE,
        "th" to TranslateLanguage.THAI
    )
    
    /**
     * Get or create ML Kit translator for a language
     */
    private suspend fun getMLKitTranslator(sourceLanguage: String): Translator? = withContext(Dispatchers.IO) {
        val mlKitLanguage = supportedLanguages[sourceLanguage.lowercase()]
            ?: return@withContext null
        
        val cacheKey = "${mlKitLanguage}_en"
        
        if (mlKitTranslators.containsKey(cacheKey)) {
            return@withContext mlKitTranslators[cacheKey]
        }
        
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(mlKitLanguage)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        
        val translator = Translation.getClient(options)
        
        // Download model if needed
        try {
            translator.downloadModelIfNeeded().await()
            mlKitTranslators[cacheKey] = translator
            translator
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Translate text using ML Kit (on-device) with cloud fallback
     */
    suspend fun translateToEnglish(
        text: String,
        sourceLanguage: String,
        useCloudFallback: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        if (text.isBlank()) {
            return@withContext Result.success("")
        }
        
        // Try ML Kit first
        val translator = getMLKitTranslator(sourceLanguage)
        if (translator != null) {
            try {
                val translatedText = translator.translate(text).await()
                return@withContext Result.success(translatedText)
            } catch (e: Exception) {
                // ML Kit translation failed, fall back to cloud if enabled
                if (!useCloudFallback) {
                    return@withContext Result.failure(e)
                }
            }
        }
        
        // Fallback to Google Cloud Translation API
        if (useCloudFallback) {
            try {
                val apiKey = ApiClient.getApiKey()
                val request = TranslateTextRequestV2(
                    q = listOf(text),
                    source = sourceLanguage,
                    target = "en"
                )
                
                val response = cloudTranslateApi.translateTextV2(apiKey, request)
                if (response.isSuccessful && response.body() != null) {
                    val translatedText = response.body()!!.data.translations.firstOrNull()?.translatedText
                    if (translatedText != null) {
                        return@withContext Result.success(translatedText)
                    }
                }
                return@withContext Result.failure(Exception("Cloud translation failed: ${response.code()}"))
            } catch (e: Exception) {
                return@withContext Result.failure(e)
            }
        }
        
        Result.failure(Exception("Translation not available for language: $sourceLanguage"))
    }
    
    /**
     * Perform cloud speech recognition
     */
    suspend fun recognizeWithCloud(
        audioBase64: String,
        languageCode: String
    ): Result<Pair<String, Float>> = withContext(Dispatchers.IO) {
        try {
            val apiKey = ApiClient.getApiKey()
            val request = SpeechRecognitionRequest(
                config = RecognitionConfig(
                    languageCode = languageCode,
                    sampleRateHertz = 16000,
                    encoding = "LINEAR16"
                ),
                audio = AudioData(content = audioBase64)
            )
            
            val response = cloudSpeechApi.recognize(apiKey, request)
            
            if (response.isSuccessful && response.body() != null) {
                val results = response.body()?.results
                if (results?.isNotEmpty() == true && results.first().alternatives.isNotEmpty()) {
                    val alternative = results.first().alternatives.first()
                    val transcript = alternative.transcript
                    val confidence = alternative.confidence ?: 0.0f
                    return@withContext Result.success(Pair(transcript, confidence))
                }
            }
            
            Result.failure(Exception("Cloud recognition failed: ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Check if confidence is below threshold
     */
    fun shouldUseCloudFallback(confidence: Float): Boolean {
        return confidence < confidenceThreshold
    }
    
    /**
     * Get SpeechRecognizer instance
     */
    fun getSpeechRecognizer(): SpeechRecognizer {
        return speechRecognizer
    }
    
    /**
     * Get supported language codes
     */
    fun getSupportedLanguages(): List<String> {
        return supportedLanguages.keys.toList()
    }
    
    /**
     * Convert language code to locale format for SpeechRecognizer
     * e.g., "es" -> "es-ES", "fr" -> "fr-FR"
     */
    fun getLocaleForLanguage(languageCode: String): Locale {
        return when (languageCode.lowercase()) {
            "es" -> Locale("es", "ES")
            "fr" -> Locale("fr", "FR")
            "de" -> Locale("de", "DE")
            "hi" -> Locale("hi", "IN")
            "ar" -> Locale("ar", "SA")
            "ko" -> Locale("ko", "KR")
            "ja" -> Locale("ja", "JP")
            "zh" -> Locale("zh", "CN")
            "pt" -> Locale("pt", "BR")
            "ru" -> Locale("ru", "RU")
            "it" -> Locale("it", "IT")
            "tr" -> Locale("tr", "TR")
            "pl" -> Locale("pl", "PL")
            "nl" -> Locale("nl", "NL")
            "sv" -> Locale("sv", "SE")
            "id" -> Locale("id", "ID")
            "vi" -> Locale("vi", "VN")
            "th" -> Locale("th", "TH")
            else -> Locale.ENGLISH
        }
    }
    
    /**
     * Cleanup resources
     */
    fun cleanup() {
        speechRecognizer.destroy()
        mlKitTranslators.values.forEach { it.close() }
        mlKitTranslators.clear()
    }
}
