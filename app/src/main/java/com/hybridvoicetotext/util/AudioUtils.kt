package com.hybridvoicetotext.util

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Utility class for audio recording and processing.
 * Handles PCM 16-bit mono audio capture for cloud speech recognition.
 */
object AudioUtils {
    
    // Audio recording configuration for Google Cloud Speech-to-Text
    private const val SAMPLE_RATE = 16000
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    private const val BUFFER_SIZE_MULTIPLIER = 2
    
    /**
     * Calculate the minimum buffer size for audio recording
     */
    fun getMinBufferSize(): Int {
        return AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
    }
    
    /**
     * Record audio and convert to base64 encoded string for Google Cloud API
     * @param durationMillis Maximum recording duration in milliseconds
     * @return Base64 encoded audio data
     */
    suspend fun recordAudioToBase64(durationMillis: Long = 5000): Result<String> = withContext(Dispatchers.IO) {
        val bufferSize = getMinBufferSize() * BUFFER_SIZE_MULTIPLIER
        
        if (bufferSize == AudioRecord.ERROR_BAD_VALUE || bufferSize == AudioRecord.ERROR) {
            return@withContext Result.failure(Exception("Invalid buffer size"))
        }
        
        val audioRecord = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }
        
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            return@withContext Result.failure(Exception("AudioRecord initialization failed"))
        }
        
        val buffer = ByteArray(bufferSize)
        val outputStream = ByteArrayOutputStream()
        var totalBytesRead = 0
        val maxBytes = (SAMPLE_RATE * 2 * durationMillis / 1000).toInt() // 16-bit = 2 bytes per sample
        
        try {
            audioRecord.startRecording()
            
            while (totalBytesRead < maxBytes) {
                val bytesRead = audioRecord.read(buffer, 0, buffer.size)
                if (bytesRead == AudioRecord.ERROR_INVALID_OPERATION || 
                    bytesRead == AudioRecord.ERROR_BAD_VALUE) {
                    break
                }
                if (bytesRead > 0) {
                    outputStream.write(buffer, 0, bytesRead)
                    totalBytesRead += bytesRead
                }
            }
            
            audioRecord.stop()
            val audioData = outputStream.toByteArray()
            val base64Audio = android.util.Base64.encodeToString(audioData, android.util.Base64.NO_WRAP)
            
            Result.success(base64Audio)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            audioRecord.release()
            outputStream.close()
        }
    }
    
    /**
     * Record audio as a flow for real-time processing
     */
    fun recordAudioFlow(): Flow<ByteArray> = flow {
        val bufferSize = getMinBufferSize() * BUFFER_SIZE_MULTIPLIER
        
        if (bufferSize == AudioRecord.ERROR_BAD_VALUE || bufferSize == AudioRecord.ERROR) {
            throw Exception("Invalid buffer size")
        }
        
        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )
        
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord.release()
            throw Exception("AudioRecord initialization failed")
        }
        
        val buffer = ByteArray(bufferSize)
        
        try {
            audioRecord.startRecording()
            
            while (true) {
                val bytesRead = audioRecord.read(buffer, 0, buffer.size)
                if (bytesRead == AudioRecord.ERROR_INVALID_OPERATION || 
                    bytesRead == AudioRecord.ERROR_BAD_VALUE) {
                    break
                }
                if (bytesRead > 0) {
                    emit(buffer.copyOf(bytesRead))
                }
            }
        } finally {
            audioRecord.stop()
            audioRecord.release()
        }
    }
    
    /**
     * Get audio configuration info
     */
    fun getAudioConfig(): AudioConfig {
        return AudioConfig(
            sampleRate = SAMPLE_RATE,
            channelConfig = CHANNEL_CONFIG,
            audioFormat = AUDIO_FORMAT,
            bufferSize = getMinBufferSize() * BUFFER_SIZE_MULTIPLIER
        )
    }
    
    data class AudioConfig(
        val sampleRate: Int,
        val channelConfig: Int,
        val audioFormat: Int,
        val bufferSize: Int
    )
}

