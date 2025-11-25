package com.hybridvoicetotext.network

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Google Cloud Translation API interface
 * 
 * TODO: Add your Google Cloud API key in TranslateApiClient.kt
 * TODO: Configure your Google Cloud project and enable Translation API
 * TODO: Set up authentication (API key or OAuth2)
 */
interface CloudTranslateApi {
    
    /**
     * Translates text from source language to target language
     * 
     * @param apiKey Google Cloud API key (passed as query parameter)
     * @param request Translation request body
     * @return Response containing translated text
     */
    @POST("v3/projects/{projectId}/locations/{location}:translateText")
    suspend fun translateText(
        @Query("key") apiKey: String,
        @Body request: TranslateTextRequest
    ): Response<TranslateTextResponse>
    
    /**
     * Alternative endpoint using v2 API (simpler, but deprecated)
     */
    @POST("language/translate/v2")
    suspend fun translateTextV2(
        @Query("key") apiKey: String,
        @Body request: TranslateTextRequestV2
    ): Response<TranslateTextResponseV2>
}

/**
 * Request model for Google Cloud Translation API v3
 */
data class TranslateTextRequest(
    val contents: List<String>,
    val sourceLanguageCode: String, // e.g., "es", "fr", "de"
    val targetLanguageCode: String = "en", // English
    val mimeType: String = "text/plain"
)

/**
 * Response model for Google Cloud Translation API v3
 */
data class TranslateTextResponse(
    val translations: List<Translation>
)

data class Translation(
    val translatedText: String,
    val detectedSourceLanguageCode: String?
)

/**
 * Request model for Google Cloud Translation API v2 (simpler alternative)
 */
data class TranslateTextRequestV2(
    val q: List<String>,
    val source: String,
    val target: String = "en",
    val format: String = "text"
)

/**
 * Response model for Google Cloud Translation API v2
 */
data class TranslateTextResponseV2(
    val data: TranslationDataV2
)

data class TranslationDataV2(
    val translations: List<TranslationV2>
)

data class TranslationV2(
    val translatedText: String,
    val detectedSourceLanguage: String?
)

