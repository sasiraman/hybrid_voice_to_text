package com.hybridvoicetotext.network

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Google Cloud Speech-to-Text API interface
 * 
 * TODO: Add your Google Cloud API key in SpeechApiClient.kt
 * TODO: Configure your Google Cloud project and enable Speech-to-Text API
 * TODO: Set up authentication (API key or OAuth2)
 */
interface CloudSpeechApi {
    
    /**
     * Performs synchronous speech recognition
     * 
     * @param apiKey Google Cloud API key (passed as query parameter)
     * @param request Speech recognition request body
     * @return Response containing recognition results
     */
    @POST("v1/speech:recognize")
    suspend fun recognize(
        @Query("key") apiKey: String,
        @Body request: SpeechRecognitionRequest
    ): Response<SpeechRecognitionResponse>
    
    /**
     * Performs long-running speech recognition (for longer audio)
     */
    @POST("v1/speech:longrunningrecognize")
    suspend fun longRunningRecognize(
        @Query("key") apiKey: String,
        @Body request: SpeechRecognitionRequest
    ): Response<LongRunningRecognizeResponse>
}

/**
 * Request model for Google Cloud Speech-to-Text API
 */
data class SpeechRecognitionRequest(
    val config: RecognitionConfig,
    val audio: AudioData
)

data class RecognitionConfig(
    val encoding: String = "LINEAR16", // PCM 16-bit
    val sampleRateHertz: Int = 16000,
    val languageCode: String, // e.g., "es-ES", "fr-FR", "en-US"
    val enableAutomaticPunctuation: Boolean = true,
    val model: String = "default", // or "video", "phone_call", "command_and_search"
    val useEnhanced: Boolean = false,
    val alternativeLanguageCodes: List<String> = emptyList()
)

data class AudioData(
    val content: String // Base64 encoded audio data
)

/**
 * Response model for Google Cloud Speech-to-Text API
 */
data class SpeechRecognitionResponse(
    val results: List<SpeechRecognitionResult>?
)

data class SpeechRecognitionResult(
    val alternatives: List<SpeechRecognitionAlternative>,
    val languageCode: String?
)

data class SpeechRecognitionAlternative(
    val transcript: String,
    val confidence: Float?,
    val words: List<WordInfo>?
)

data class WordInfo(
    val startTime: String?,
    val endTime: String?,
    val word: String,
    val confidence: Float?
)

data class LongRunningRecognizeResponse(
    val name: String // Operation name for polling
)

