package com.hybridvoicetotext.viewmodel

import android.app.Application
import android.content.Intent
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hybridvoicetotext.repository.SpeechRepository
import com.hybridvoicetotext.util.AudioUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * ViewModel for managing speech recognition and translation state
 */
class SpeechViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = SpeechRepository(application)
    private val speechRecognizer = repository.getSpeechRecognizer()
    
    // UI State
    private val _uiState = MutableStateFlow(SpeechUiState())
    val uiState: StateFlow<SpeechUiState> = _uiState.asStateFlow()
    
    // Selected language code (e.g., "es", "fr", "de")
    private var selectedLanguageCode: String = "en"
    
    // High accuracy mode flag
    private var highAccuracyMode: Boolean = false
    
    // Audio recording for cloud fallback
    private var isRecordingForCloud: Boolean = false
    
    init {
        setupRecognitionListener()
    }
    
    /**
     * Setup SpeechRecognizer listener
     */
    private fun setupRecognitionListener() {
        val recognitionListener = object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {
                _uiState.value = _uiState.value.copy(
                    isListening = true,
                    error = null
                )
            }
            
            override fun onBeginningOfSpeech() {
                // Speech detected
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Audio level changed
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // Audio buffer received
            }
            
            override fun onEndOfSpeech() {
                _uiState.value = _uiState.value.copy(isListening = false)
            }
            
            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                    else -> "Unknown error: $error"
                }
                
                _uiState.value = _uiState.value.copy(
                    isListening = false,
                    error = errorMessage
                )
                
                // If error and we're not in high accuracy mode, try cloud fallback
                if (error == SpeechRecognizer.ERROR_NO_MATCH && !highAccuracyMode) {
                    viewModelScope.launch {
                        tryCloudFallback()
                    }
                }
            }
            
            override fun onResults(results: android.os.Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val confidenceScores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                
                if (matches != null && matches.isNotEmpty()) {
                    val transcript = matches[0]
                    val confidence = confidenceScores?.getOrNull(0) ?: 0.0f
                    
                    viewModelScope.launch {
                        processRecognitionResult(transcript, confidence, isLocal = true)
                    }
                } else {
                    // No results, try cloud fallback
                    if (!highAccuracyMode) {
                        viewModelScope.launch {
                            tryCloudFallback()
                        }
                    }
                }
            }
            
            override fun onPartialResults(partialResults: android.os.Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (matches != null && matches.isNotEmpty()) {
                    val partialText = matches[0]
                    _uiState.value = _uiState.value.copy(
                        transcription = partialText,
                        isPartialResult = true
                    )
                }
            }
            
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {
                // Event received
            }
        }
        
        speechRecognizer.setRecognitionListener(recognitionListener)
    }
    
    /**
     * Start speech recognition
     */
    fun startListening(languageCode: String, useHighAccuracy: Boolean = false) {
        if (!SpeechRecognizer.isRecognitionAvailable(getApplication())) {
            _uiState.value = _uiState.value.copy(
                error = "Speech recognition not available on this device"
            )
            return
        }
        
        selectedLanguageCode = languageCode
        highAccuracyMode = useHighAccuracy
        
        // If high accuracy mode, record audio for cloud immediately
        if (useHighAccuracy) {
            viewModelScope.launch {
                startCloudRecording()
            }
        }
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, repository.getLocaleForLanguage(languageCode).toString())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        
        speechRecognizer.startListening(intent)
        
        // Also start recording audio for potential cloud fallback
        if (!useHighAccuracy) {
            viewModelScope.launch {
                startCloudRecording()
            }
        }
    }
    
    /**
     * Stop speech recognition
     */
    fun stopListening() {
        speechRecognizer.stopListening()
        isRecordingForCloud = false
        _uiState.value = _uiState.value.copy(isListening = false)
    }
    
    /**
     * Process recognition result (local or cloud)
     */
    private suspend fun processRecognitionResult(
        transcript: String,
        confidence: Float,
        isLocal: Boolean
    ) {
        _uiState.value = _uiState.value.copy(
            transcription = transcript,
            confidence = confidence,
            isPartialResult = false,
            engineType = if (isLocal) EngineType.LOCAL else EngineType.CLOUD
        )
        
        // Check if we need cloud fallback
        val needsCloudFallback = repository.shouldUseCloudFallback(confidence) && !highAccuracyMode
        
        if (needsCloudFallback && isLocal) {
            // Try cloud fallback
            viewModelScope.launch {
                tryCloudFallback()
            }
        } else {
            // Translate the result
            translateText(transcript)
        }
    }
    
    /**
     * Try cloud fallback for speech recognition
     */
    private suspend fun tryCloudFallback() {
        _uiState.value = _uiState.value.copy(
            engineType = EngineType.CLOUD,
            isProcessing = true
        )
        
        // Get recorded audio
        val audioResult = AudioUtils.recordAudioToBase64(durationMillis = 5000)
        
        audioResult.fold(
            onSuccess = { audioBase64 ->
                // Convert language code to Google Cloud format (e.g., "es" -> "es-ES")
                val cloudLanguageCode = getCloudLanguageCode(selectedLanguageCode)
                
                val recognitionResult = repository.recognizeWithCloud(audioBase64, cloudLanguageCode)
                recognitionResult.fold(
                    onSuccess = { (transcript, confidence) ->
                        processRecognitionResult(transcript, confidence, isLocal = false)
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            error = "Cloud recognition failed: ${error.message}",
                            isProcessing = false
                        )
                    }
                )
            },
            onFailure = { error ->
                _uiState.value = _uiState.value.copy(
                    error = "Audio recording failed: ${error.message}",
                    isProcessing = false
                )
            }
        )
    }
    
    /**
     * Start recording audio for cloud fallback
     */
    private suspend fun startCloudRecording() {
        isRecordingForCloud = true
        // Audio recording happens in background for potential cloud fallback
    }
    
    /**
     * Translate text to English
     */
    private suspend fun translateText(text: String) {
        if (text.isBlank() || selectedLanguageCode.lowercase() == "en") {
            _uiState.value = _uiState.value.copy(
                translation = text,
                isProcessing = false
            )
            return
        }
        
        _uiState.value = _uiState.value.copy(isProcessing = true)
        
        val translationResult = repository.translateToEnglish(text, selectedLanguageCode)
        translationResult.fold(
            onSuccess = { translatedText ->
                _uiState.value = _uiState.value.copy(
                    translation = translatedText,
                    isProcessing = false
                )
            },
            onFailure = { error ->
                _uiState.value = _uiState.value.copy(
                    error = "Translation failed: ${error.message}",
                    isProcessing = false
                )
            }
        )
    }
    
    /**
     * Get supported languages
     */
    fun getSupportedLanguages(): List<String> {
        return repository.getSupportedLanguages()
    }
    
    /**
     * Convert language code to Google Cloud format
     */
    private fun getCloudLanguageCode(languageCode: String): String {
        return when (languageCode.lowercase()) {
            "es" -> "es-ES"
            "fr" -> "fr-FR"
            "de" -> "de-DE"
            "hi" -> "hi-IN"
            "ar" -> "ar-SA"
            "ko" -> "ko-KR"
            "ja" -> "ja-JP"
            "zh" -> "zh-CN"
            "pt" -> "pt-BR"
            "ru" -> "ru-RU"
            "it" -> "it-IT"
            "tr" -> "tr-TR"
            "pl" -> "pl-PL"
            "nl" -> "nl-NL"
            "sv" -> "sv-SE"
            "id" -> "id-ID"
            "vi" -> "vi-VN"
            "th" -> "th-TH"
            else -> "en-US"
        }
    }
    
    /**
     * Clear error
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    /**
     * Set selected language
     */
    fun setSelectedLanguage(languageCode: String) {
        selectedLanguageCode = languageCode
    }
    
    override fun onCleared() {
        super.onCleared()
        repository.cleanup()
    }
}

/**
 * UI State data class
 */
data class SpeechUiState(
    val transcription: String = "",
    val translation: String = "",
    val confidence: Float = 0.0f,
    val isListening: Boolean = false,
    val isProcessing: Boolean = false,
    val isPartialResult: Boolean = false,
    val engineType: EngineType = EngineType.LOCAL,
    val error: String? = null
)

/**
 * Engine type indicator
 */
enum class EngineType {
    LOCAL,
    CLOUD
}

