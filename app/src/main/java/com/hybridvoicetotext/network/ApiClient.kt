package com.hybridvoicetotext.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * API Client configuration for Google Cloud services
 * 
 * TODO: Replace with your actual Google Cloud API key
 * TODO: Consider using BuildConfig or secure storage for API keys
 */
object ApiClient {
    
    // TODO: ADD YOUR GOOGLE CLOUD API KEY HERE
    // You can get your API key from: https://console.cloud.google.com/apis/credentials
    private const val GOOGLE_CLOUD_API_KEY = "YOUR_GOOGLE_CLOUD_API_KEY_HERE"
    
    // Google Cloud API base URLs
    private const val SPEECH_API_BASE_URL = "https://speech.googleapis.com/"
    private const val TRANSLATE_API_BASE_URL = "https://translation.googleapis.com/"
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    private val speechRetrofit = Retrofit.Builder()
        .baseUrl(SPEECH_API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val translateRetrofit = Retrofit.Builder()
        .baseUrl(TRANSLATE_API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    val speechApi: CloudSpeechApi = speechRetrofit.create(CloudSpeechApi::class.java)
    val translateApi: CloudTranslateApi = translateRetrofit.create(CloudTranslateApi::class.java)
    
    /**
     * Get the API key (in production, use secure storage)
     */
    fun getApiKey(): String {
        // TODO: Implement secure storage for API key
        // For now, return the constant (replace with actual key)
        if (GOOGLE_CLOUD_API_KEY == "YOUR_GOOGLE_CLOUD_API_KEY_HERE") {
            throw IllegalStateException(
                "Google Cloud API key not configured. " +
                "Please add your API key in ApiClient.kt"
            )
        }
        return GOOGLE_CLOUD_API_KEY
    }
}

