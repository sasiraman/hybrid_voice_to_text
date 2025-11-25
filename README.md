# Hybrid Voice to Text Android App

A complete Android application that performs hybrid speech-to-text recognition with automatic translation to English.

## Features

🔥 **Hybrid Speech Recognition**
- Primary: Android SpeechRecognizer (local, offline-capable)
- Fallback: Google Cloud Speech-to-Text (when confidence < 0.60 or high accuracy mode)

🌐 **Translation**
- Primary: ML Kit Translation (on-device)
- Fallback: Google Cloud Translation API

📱 **User Features**
- Language selection dropdown (18+ languages)
- Live transcription display
- English translation display
- Engine indicator (Local/Cloud)
- Confidence score visualization
- High accuracy mode toggle
- Error handling and retry logic

## Architecture

- **MVVM** architecture with Jetpack Compose
- **Repository pattern** for data handling
- **Coroutines & Flow** for asynchronous operations
- **Retrofit** for Google Cloud API calls

## Setup Instructions

### 1. Google Cloud API Key

1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Create a new project or select an existing one
3. Enable the following APIs:
   - **Speech-to-Text API**
   - **Cloud Translation API**
4. Create credentials (API Key)
5. Open `app/src/main/java/com/hybridvoicetotext/network/ApiClient.kt`
6. Replace `YOUR_GOOGLE_CLOUD_API_KEY_HERE` with your actual API key:

```kotlin
private const val GOOGLE_CLOUD_API_KEY = "your-actual-api-key-here"
```

### 2. Build the Project

```bash
./gradlew build
```

### 3. Run on Device/Emulator

```bash
./gradlew installDebug
```

## Project Structure

```
app/
├── src/main/java/com/hybridvoicetotext/
│   ├── MainActivity.kt                 # Main entry point
│   ├── ui/
│   │   ├── MainScreen.kt               # Main Compose UI
│   │   └── PermissionRequestScreen.kt # Permission request UI
│   ├── viewmodel/
│   │   └── SpeechViewModel.kt         # MVVM ViewModel
│   ├── repository/
│   │   └── SpeechRepository.kt       # Business logic & data handling
│   ├── network/
│   │   ├── ApiClient.kt               # Retrofit client setup
│   │   ├── CloudSpeechApi.kt         # Speech-to-Text API interface
│   │   └── CloudTranslateApi.kt      # Translation API interface
│   └── util/
│       └── AudioUtils.kt             # Audio recording utilities
```

## Supported Languages

- Spanish (es)
- French (fr)
- German (de)
- Hindi (hi)
- Arabic (ar)
- Korean (ko)
- Japanese (ja)
- Chinese (zh)
- Portuguese (pt)
- Russian (ru)
- Italian (it)
- Turkish (tr)
- Polish (pl)
- Dutch (nl)
- Swedish (sv)
- Indonesian (id)
- Vietnamese (vi)
- Thai (th)

**TODO**: Customize language list in `SpeechRepository.kt` if needed.

## How It Works

1. **User selects language** and taps "Start Speaking"
2. **Local recognition** starts using Android SpeechRecognizer
3. **Confidence check**: If confidence < 0.60, automatically falls back to Google Cloud
4. **Translation**: Recognized text is translated to English using ML Kit (on-device)
5. **Cloud fallback**: If ML Kit fails, uses Google Cloud Translation API

## Permissions

- `RECORD_AUDIO` - Required for speech recognition
- `INTERNET` - Required for cloud APIs

## Configuration

### Confidence Threshold

Default: 0.60 (60%)

To change, modify in `SpeechRepository.kt`:
```kotlin
private val confidenceThreshold = 0.60f
```

### High Accuracy Mode

When enabled, always uses Google Cloud Speech-to-Text API for maximum accuracy.

## Dependencies

- Jetpack Compose
- ViewModel & LiveData
- Coroutines
- ML Kit Translation
- Retrofit & OkHttp
- Accompanist Permissions

## Troubleshooting

### "Speech recognition not available"
- Ensure device has Google services
- Check if speech recognition is enabled in device settings

### "Google Cloud API key not configured"
- Add your API key in `ApiClient.kt`
- Ensure APIs are enabled in Google Cloud Console

### Translation fails
- ML Kit models download automatically on first use
- Ensure internet connection for cloud fallback
- Check API key permissions

## License

This project is provided as-is for educational and development purposes.

