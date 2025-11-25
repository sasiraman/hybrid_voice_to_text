package com.hybridvoicetotext.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hybridvoicetotext.viewmodel.EngineType
import com.hybridvoicetotext.viewmodel.SpeechUiState
import com.hybridvoicetotext.viewmodel.SpeechViewModel

/**
 * Main screen composable with all UI components
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: SpeechViewModel,
    onRequestPermission: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    
    // Language selection state
    var expanded by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("es") }
    val supportedLanguages = remember { viewModel.getSupportedLanguages() }
    
    // High accuracy mode toggle
    var highAccuracyMode by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Title
        Text(
            text = "Hybrid Voice to Text",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        
        // Language Selection Dropdown
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Select Input Language",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = getLanguageDisplayName(selectedLanguage),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        supportedLanguages.forEach { languageCode ->
                            DropdownMenuItem(
                                text = { Text(getLanguageDisplayName(languageCode)) },
                                onClick = {
                                    selectedLanguage = languageCode
                                    expanded = false
                                    viewModel.setSelectedLanguage(languageCode)
                                }
                            )
                        }
                    }
                }
            }
        }
        
        // High Accuracy Mode Toggle
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "High Accuracy Mode (Use Cloud)",
                    style = MaterialTheme.typography.titleMedium
                )
                Switch(
                    checked = highAccuracyMode,
                    onCheckedChange = { highAccuracyMode = it }
                )
            }
        }
        
        // Start/Stop Button
        Button(
            onClick = {
                if (uiState.isListening) {
                    viewModel.stopListening()
                } else {
                    viewModel.startListening(selectedLanguage, highAccuracyMode)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(
                imageVector = if (uiState.isListening) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (uiState.isListening) "Stop Speaking" else "Start Speaking",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        
        // Engine Type Indicator
        if (uiState.transcription.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when (uiState.engineType) {
                        EngineType.LOCAL -> Color(0xFF4CAF50).copy(alpha = 0.1f)
                        EngineType.CLOUD -> Color(0xFF2196F3).copy(alpha = 0.1f)
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Engine: ",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = when (uiState.engineType) {
                            EngineType.LOCAL -> "Local (Offline)"
                            EngineType.CLOUD -> "Cloud (Online)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = when (uiState.engineType) {
                            EngineType.LOCAL -> Color(0xFF4CAF50)
                            EngineType.CLOUD -> Color(0xFF2196F3)
                        }
                    )
                }
            }
        }
        
        // Confidence Score
        if (uiState.confidence > 0f) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Confidence Score",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = uiState.confidence,
                        modifier = Modifier.fillMaxWidth(),
                        color = when {
                            uiState.confidence >= 0.8f -> Color(0xFF4CAF50)
                            uiState.confidence >= 0.6f -> Color(0xFFFF9800)
                            else -> Color(0xFFF44336)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${(uiState.confidence * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        
        // Transcription Box
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Transcription",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (uiState.isPartialResult) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "(Partial)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                if (uiState.transcription.isNotEmpty()) {
                    Text(
                        text = uiState.transcription,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth(),
                        color = if (uiState.isPartialResult) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                } else {
                    Text(
                        text = "Transcription will appear here...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
        
        // Translation Box
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Translation (English)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                
                if (uiState.translation.isNotEmpty()) {
                    Text(
                        text = uiState.translation,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "English translation will appear here...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
        
        // Processing Indicator
        if (uiState.isProcessing) {
            CircularProgressIndicator(
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "Processing...",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        
        // Error Display
        uiState.error?.let { error ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Error",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.clearError() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }
    }
}

/**
 * Get display name for language code
 */
private fun getLanguageDisplayName(languageCode: String): String {
    return when (languageCode.lowercase()) {
        "es" -> "Spanish (Español)"
        "fr" -> "French (Français)"
        "de" -> "German (Deutsch)"
        "hi" -> "Hindi (हिन्दी)"
        "ar" -> "Arabic (العربية)"
        "ko" -> "Korean (한국어)"
        "ja" -> "Japanese (日本語)"
        "zh" -> "Chinese (中文)"
        "pt" -> "Portuguese (Português)"
        "ru" -> "Russian (Русский)"
        "it" -> "Italian (Italiano)"
        "tr" -> "Turkish (Türkçe)"
        "pl" -> "Polish (Polski)"
        "nl" -> "Dutch (Nederlands)"
        "sv" -> "Swedish (Svenska)"
        "id" -> "Indonesian (Bahasa Indonesia)"
        "vi" -> "Vietnamese (Tiếng Việt)"
        "th" -> "Thai (ไทย)"
        else -> "English"
    }
}

