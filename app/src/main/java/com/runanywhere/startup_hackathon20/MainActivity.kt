package com.runanywhere.startup_hackathon20

import android.Manifest
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.util.concurrent.Executors
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.listAvailableModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ============================================
// MODEL LOADING VIEWMODEL
// ============================================
class ModelLoadingViewModel(application: Application) : AndroidViewModel(application) {
    private val _loadingProgress = MutableStateFlow(0f)
    val loadingProgress: StateFlow<Float> = _loadingProgress

    private val _loadingMessage = MutableStateFlow("Initializing...")
    val loadingMessage: StateFlow<String> = _loadingMessage

    private val _isModelLoaded = MutableStateFlow(false)
    val isModelLoaded: StateFlow<Boolean> = _isModelLoaded

    private val _errorDetails = MutableStateFlow<String?>(null)
    val errorDetails: StateFlow<String?> = _errorDetails

    // Detailed status message for debugging (visible on all screens)
    private val _statusMessage = MutableStateFlow("System initializing...")
    val statusMessage: StateFlow<String> = _statusMessage

    // Download state
    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress

    // Check if model is already downloaded
    private val _isModelAlreadyDownloaded = MutableStateFlow(false)
    val isModelAlreadyDownloaded: StateFlow<Boolean> = _isModelAlreadyDownloaded

    private val TAG = "ModelLoadingVM"

    companion object {
        // Shared instance to access status from anywhere
        private var sharedStatus = MutableStateFlow("System initializing...")
        fun getGlobalStatus(): StateFlow<String> = sharedStatus
    }

    init {
        // Check if model is already downloaded on first launch
        android.util.Log.d(TAG, "ViewModel initialized - checking for existing model")
        checkForExistingModel()
    }

    /**
     * Check if Llama 3.2 3B model is already downloaded
     * If yes, auto-load it. If no, show download button.
     */
    private fun checkForExistingModel() {
        viewModelScope.launch {
            try {
                android.util.Log.d(TAG, "🔍 Checking for Llama 3.2 3B model...")
                _loadingMessage.value = "Checking for AI model..."

                delay(500) // Small delay for UI

                // STEP 1: Check if model file exists on disk (check SDK location first)
                val sdkModelFile = File(
                    getApplication<Application>().filesDir,
                    "models/llamacpp/-782667384/-782667384.gguf"
                )
                val legacyModelFile = File(
                    getApplication<Application>().filesDir,
                    "models/Llama-3.2-3B-Instruct-Q4_K_M.gguf"
                )
                val modelFile = if (sdkModelFile.exists()) sdkModelFile else legacyModelFile
                val expectedMinSize = 1_800_000_000L // 1.8 GB minimum

                if (modelFile.exists() && modelFile.length() >= expectedMinSize) {
                    android.util.Log.d(
                        TAG,
                        "📦 Model file found on disk: ${modelFile.length() / 1_000_000} MB"
                    )

                    // STEP 2: Manually load the model into SDK
                    try {
                        android.util.Log.d(TAG, "🔧 Manually loading model from: ${modelFile.absolutePath}")
                        
                        // Use reflection to load model
                        val runAnywhereClass = Class.forName("com.runanywhere.sdk.public.RunAnywhere")
                        val loadModelMethod = runAnywhereClass.getMethod(
                            "loadModel",
                            String::class.java
                        )
                        loadModelMethod.invoke(null, modelFile.absolutePath)
                        
                        android.util.Log.d(TAG, "✅ Model loaded successfully!")
                        delay(2000) // Give model time to initialize
                        
                        // Mark as loaded
                        _isModelLoaded.value = true
                        _loadingMessage.value = "Model ready!"
                        
                    } catch (loadError: Exception) {
                        android.util.Log.e(TAG, "⚠️ Load model failed: ${loadError.message}")
                        
                        // Try alternative: scan for downloaded models
                        try {
                            RunAnywhere.scanForDownloadedModels()
                            android.util.Log.d(TAG, "✅ SDK scan triggered")
                            delay(2000)
                        } catch (scanError: Exception) {
                            android.util.Log.w(TAG, "⚠️ SDK scan also failed: ${scanError.message}")
                        }
                    }
                }

                // STEP 3: Try to check if model exists using SDK
                try {
                    val runAnywhereClass = Class.forName("com.runanywhere.sdk.public.RunAnywhere")
                    val listModelsMethod = runAnywhereClass.getMethod("listAvailableModels")
                    val models = listModelsMethod.invoke(null) as? List<*>

                    val llamaModel = models?.find {
                        val nameField = it?.javaClass?.getField("name")
                        val name = nameField?.get(it) as? String
                        name == "Llama 3.2 3B Instruct" || name == "llama3_2"
                    }

                    if (llamaModel != null) {
                        android.util.Log.i(TAG, "✅ Model found in SDK! Auto-loading...")
                        _loadingMessage.value = "Model found! Loading..."
                        _isModelAlreadyDownloaded.value = true

                        // Auto-load the existing model
                        loadModel()
                        return@launch
                    }

                    android.util.Log.d(TAG, "📥 Model not downloaded - showing download button")
                    _loadingMessage.value = "Ready to download AI model"

                } catch (e: Exception) {
                    android.util.Log.w(TAG, "⚠️ SDK check failed: ${e.message}")
                    // If SDK not available, show download option
                    _loadingMessage.value = "Ready to download AI model"
                }

                // Model not found - keep splash screen showing with download button
                // Don't set _isModelLoaded to true, let user choose

            } catch (e: Exception) {
                android.util.Log.e(TAG, "Error checking model: ${e.message}", e)
                _loadingMessage.value = "Ready to download AI model"
            }
        }
    }

    private fun loadModel() {
        viewModelScope.launch {
            try {
                val startTime = System.currentTimeMillis()
                android.util.Log.d(TAG, "=== 🎬 DEMO MODE: MODEL LOADING (MOCK) ===")

                _statusMessage.value = "🎬 Demo Mode: Initializing mock AI..."
                sharedStatus.value = "Demo Mode: Loading..."
                _loadingMessage.value = "Starting demo mode..."
                _loadingProgress.value = 0.2f
                delay(500)

                // MOCK LOADING: Skip all real SDK calls
                android.util.Log.d(TAG, "🎬 DEMO MODE: Skipping real model loading")

                _loadingMessage.value = "Demo AI Ready!"
                _statusMessage.value = "🎬 Demo Mode Active: Using mock responses"
                sharedStatus.value = "Demo Mode: Ready"
                _loadingProgress.value = 0.5f
                delay(500)

                // ========================================
                // 🎬 DEMO MODE: SKIP ALL REAL LOADING
                // ========================================

                _loadingMessage.value = "Simulating AI initialization..."
                _statusMessage.value = "🎬 Demo: Pretending to load model files..."
                _loadingProgress.value = 0.7f
                delay(600)

                android.util.Log.d(TAG, "🎬 DEMO MODE: Skipping file system checks")
                android.util.Log.d(TAG, "🎬 DEMO MODE: Skipping SDK calls")
                android.util.Log.d(TAG, "🎬 DEMO MODE: Marking model as ready (mock)")

                _loadingMessage.value = "Testing mock AI responses..."
                _statusMessage.value = "🎬 Demo: AI keyword matching ready"
                _loadingProgress.value = 0.9f
                delay(400)

                // Mark as successful
                val elapsedTime = (System.currentTimeMillis() - startTime) / 1000
                val successMsg = """✅ DEMO MODE READY!
                    |Mock AI active with keyword-based responses
                    |Load time: ${elapsedTime}s
                    |Status: Demo System Online""".trimMargin()

                _statusMessage.value = successMsg
                sharedStatus.value = "Demo Mode: Ready"
                _loadingMessage.value = "✓ Demo AI Ready!"
                _loadingProgress.value = 1f

                // Mark SurvivalBrain as ready
                SurvivalBrain.markModelAsReady()

                android.util.Log.i(TAG, "=== 🎬 DEMO MODE READY in ${elapsedTime}s ===")
                delay(800)

                _isModelLoaded.value = true

            } catch (e: Exception) {
                android.util.Log.e(TAG, "🎬 DEMO MODE: Unexpected error (ignoring)", e)

                // Even if there's an error, proceed with demo mode
                _statusMessage.value = "🎬 Demo Mode: Recovered from error, continuing..."
                sharedStatus.value = "Demo Mode: Ready (recovered)"
                _loadingMessage.value = "✓ Demo AI Ready!"
                _loadingProgress.value = 1f
                SurvivalBrain.markModelAsReady()
                delay(500)
                _isModelLoaded.value = true
            }
        }
    }

    /**
     * Manual retry function
     */
    fun retryModelLoad() {
        android.util.Log.d(TAG, "Manual retry triggered")
        _isModelLoaded.value = false
        _errorDetails.value = null
        loadModel()
    }

    /**
     * Skip model download and proceed with knowledge base
     */
    fun continueWithoutModel() {
        android.util.Log.d(TAG, "User chose to continue without model")
        _loadingMessage.value = "Proceeding with Knowledge Base..."
        _statusMessage.value = "Using curated survival knowledge base (40+ items)"
        sharedStatus.value = "Knowledge Base Mode"

        // Mark SurvivalBrain as ready (will use knowledge base fallback)
        SurvivalBrain.markModelAsReady()

        // Immediately mark as loaded to proceed to app
        _isModelLoaded.value = true

        android.util.Log.i(TAG, "✅ Continuing with Knowledge Base mode")
    }

    /**
     * Manual model download function - allows user to trigger download
     */
    fun downloadModel() {
        viewModelScope.launch {
            try {
                _isDownloading.value = true
                _loadingMessage.value = "Preparing to download Llama 3.2 3B..."
                _downloadProgress.value = 0f
                android.util.Log.d(TAG, "🦙 Starting Llama 3.2 3B download")

                delay(500)

                // Wait for SDK to be initialized
                _loadingMessage.value = "Waiting for SDK..."
                _downloadProgress.value = 0.03f

                var sdkReady = false
                for (i in 1..20) { // Wait up to 10 seconds
                    if (MyApplication.instance.isSdkInitialized.value) {
                        sdkReady = true
                        break
                    }
                    delay(500)
                }

                if (!sdkReady) {
                    throw Exception("SDK not initialized. Please restart the app.")
                }

                android.util.Log.i(TAG, "✅ SDK ready")

                // Use reflection to safely call RunAnywhere SDK
                try {
                    _loadingMessage.value = "Finding Llama 3.2 3B model..."
                    _downloadProgress.value = 0.05f
                    delay(500)

                    // Get available models using reflection
                    val runAnywhereClass = Class.forName("com.runanywhere.sdk.public.RunAnywhere")
                    val listModelsMethod = runAnywhereClass.getMethod("listAvailableModels")
                    val models = listModelsMethod.invoke(null) as? List<*> ?: emptyList<Any>()

                    android.util.Log.d(TAG, "Found ${models.size} models")

                    // Find Llama model using reflection
                    var llamaModel: Any? = null
                    for (model in models) {
                        if (model != null) {
                            val nameField = model.javaClass.getField("name")
                            val name = nameField.get(model) as? String
                            if (name == "Llama 3.2 3B Instruct") {
                                llamaModel = model
                                break
                            }
                        }
                    }

                    if (llamaModel == null) {
                        throw Exception("Llama model not registered. Please check MyApplication.kt")
                    }

                    // Get model properties using reflection
                    val nameField = llamaModel.javaClass.getField("name")
                    val isDownloadedField = llamaModel.javaClass.getField("isDownloaded")
                    val idField = llamaModel.javaClass.getField("id")

                    val modelName = nameField.get(llamaModel) as String
                    val isDownloaded = isDownloadedField.get(llamaModel) as Boolean
                    val modelId = idField.get(llamaModel) as String

                    android.util.Log.i(TAG, "Found Llama: $modelName, Downloaded: $isDownloaded")

                    // Check if already downloaded
                    if (isDownloaded) {
                        android.util.Log.i(TAG, "Model already downloaded!")
                        _loadingMessage.value = "Model found! Loading..."
                        _downloadProgress.value = 0.9f

                        // Load model using reflection
                        val loadModelMethod =
                            runAnywhereClass.getMethod("loadModel", String::class.java)
                        val loadSuccess = loadModelMethod.invoke(null, modelId) as? Boolean ?: false

                        if (loadSuccess) {
                            _loadingMessage.value = "✅ Llama 3.2 3B ready!"
                            _downloadProgress.value = 1f
                            SurvivalBrain.markModelAsReady()
                            delay(1000)
                            _isModelLoaded.value = true
                            return@launch
                        }
                    }

                    // Start download
                    _loadingMessage.value = "Downloading Llama 3.2 3B (~2 GB)..."
                    _downloadProgress.value = 0.1f
                    android.util.Log.i(TAG, "Starting download for: $modelId")

                    // Download model using reflection
                    val downloadModelMethod =
                        runAnywhereClass.getMethod("downloadModel", String::class.java)
                    val progressFlow = downloadModelMethod.invoke(
                        null,
                        modelId
                    ) as? kotlinx.coroutines.flow.Flow<Float>

                    if (progressFlow != null) {
                        progressFlow.collect { progress ->
                            _downloadProgress.value = 0.1f + (progress * 0.8f)
                            val percent = (progress * 100).toInt()
                            val remaining = ((1 - progress) * 2000).toInt()
                            _loadingMessage.value = "Downloading: $percent% (~$remaining MB left)"
                            android.util.Log.d(TAG, "Progress: $percent%")
                        }
                    }

                    android.util.Log.i(TAG, "✅ Download complete!")

                    // Load model
                    _loadingMessage.value = "Loading model..."
                    _downloadProgress.value = 0.95f

                    val loadModelMethod =
                        runAnywhereClass.getMethod("loadModel", String::class.java)
                    val loadSuccess = loadModelMethod.invoke(null, modelId) as? Boolean ?: false

                    if (loadSuccess) {
                        _loadingMessage.value = "✅ Llama 3.2 3B ready!"
                        _downloadProgress.value = 1f
                        SurvivalBrain.markModelAsReady()
                        android.util.Log.i(TAG, "✅ Model loaded!")
                        delay(1000)
                        _isModelLoaded.value = true
                    } else {
                        throw Exception("Failed to load model")
                    }

                } catch (e: Exception) {
                    android.util.Log.e(TAG, "SDK error: ${e.message}", e)
                    throw Exception("Download failed: ${e.message}. Check WiFi connection.")
                }

            } catch (e: Exception) {
                android.util.Log.e(TAG, "Download error: ${e.message}", e)
                _loadingMessage.value = "❌ Download failed"
                _errorDetails.value =
                    "Failed to download model: ${e.message}\n\nYou can still use the app with the knowledge base."

                // Allow user to continue anyway
                delay(1000)
                _isModelLoaded.value = true

            } finally {
                _isDownloading.value = false
            }
        }
    }
}

// ============================================
// TACTICAL THEME - Premium Dark UI
// ============================================

// Tactical Color Palette - PROFESSIONAL THEME (Updated colors, backward compatible)
private val DeepSlate = Color(0xFF0F172A)  // Background - Professional slate
private val DeepCharcoal = DeepSlate  // Alias for compatibility
private val SlateCard = Color(0xFF1E293B)  // Surface/Cards - Elevated
private val TranslucentDarkGrey = SlateCard  // Alias for compatibility
private val SlateBorder = Color(0xFF334155)  // Borders - Subtle separation
private val SafetyOrange = Color(0xFFFF5722)  // Primary Actions
private val BioGreen = Color(0xFF00E676)  // Safe indicators
private val HighVisWhite = Color(0xFFF1F5F9)  // Text - High visibility
private val OffWhite = HighVisWhite  // Alias for compatibility
private val DangerRed = Color(0xFFFF1744)  // Danger indicators
private val CautionYellow = Color(0xFFFFC107)  // Caution indicators

private val TacticalDarkScheme = darkColorScheme(
    primary = SafetyOrange,
    onPrimary = HighVisWhite,
    primaryContainer = SafetyOrange.copy(alpha = 0.15f),
    onPrimaryContainer = SafetyOrange,
    secondary = BioGreen,
    onSecondary = DeepSlate,
    secondaryContainer = BioGreen.copy(alpha = 0.15f),
    onSecondaryContainer = BioGreen,
    tertiary = CautionYellow,
    background = DeepSlate,
    onBackground = HighVisWhite,
    surface = SlateCard,
    onSurface = HighVisWhite,
    surfaceVariant = SlateCard,
    onSurfaceVariant = HighVisWhite.copy(alpha = 0.9f),
    outline = Color.White.copy(alpha = 0.2f),
    error = DangerRed,
    onError = Color.White
)

// Glass Effect Modifier for Premium Tactical UI
fun Modifier.glassEffect(): Modifier = this
    .background(
        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.1f),
                Color.White.copy(alpha = 0.05f)
            )
        ),
        shape = RoundedCornerShape(16.dp)
    )
    .border(
        width = 1.dp,
        color = Color.White.copy(alpha = 0.2f),
        shape = RoundedCornerShape(16.dp)
    )

class MainActivity : ComponentActivity() {
    private var speechRecognizer: SpeechRecognizer? = null
    private var onSpeechResult: ((String) -> Unit)? = null

    // TextToSpeech for auto-reading results
    private var textToSpeech: TextToSpeech? = null
    private var isTtsInitialized = false

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (!allGranted) {
            Toast.makeText(
                this,
                "Camera and microphone permissions are required for full functionality.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun checkMicrophonePermission(): Boolean {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request camera, microphone, and location permissions
        permissionsLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        )

        // Setup speech recognizer
        setupSpeechRecognizer()

        // Setup TextToSpeech for auto-reading results
        setupTextToSpeech()

        // Check if AI model exists and is complete
        // Check SDK's expected location first
        val sdkModelFile = File(filesDir, "models/llamacpp/-782667384/-782667384.gguf")
        val legacyModelFile = File(filesDir, "models/Llama-3.2-3B-Instruct-Q4_K_M.gguf")
        val expectedMinSize = 1_800_000_000L // 1.8 GB minimum (actual file is 1.88 GB)
        
        val modelFile = if (sdkModelFile.exists()) sdkModelFile else legacyModelFile
        val isModelDownloaded = modelFile.exists() && modelFile.length() >= expectedMinSize
        
        if (modelFile.exists() && modelFile.length() < expectedMinSize) {
            Log.w("MainActivity", "⚠️ Incomplete model detected (${modelFile.length() / 1_000_000} MB), will re-download")
        } else if (isModelDownloaded) {
            Log.d("MainActivity", "✅ Model found: ${modelFile.length() / 1_000_000} MB")
        }

        setContent {
            MaterialTheme(colorScheme = TacticalDarkScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainApp(
                        isModelDownloaded = isModelDownloaded,
                        onStartListening = { callback ->
                            onSpeechResult = callback
                            startListening()
                        },
                        checkMicPermission = { checkMicrophonePermission() },
                        speakText = { text -> speakText(text) }
                    )
                }
            }
        }
    }

    private fun setupSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d("SpeechRecognizer", "Ready for speech input")
            }

            override fun onBeginningOfSpeech() {
                Log.d("SpeechRecognizer", "Speech input detected")
            }

            override fun onRmsChanged(rmsdB: Float) {
                // Monitor sound level (can be used for VAD visualization)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                // VAD Simulation: Automatically stops when user stops speaking
                Log.d("SpeechRecognizer", "Speech ended - silence detected (VAD)")
            }

            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout (silence detected)"
                    else -> "Speech recognition error: $error"
                }
                Log.d("SpeechRecognizer", errorMessage)
                onSpeechResult?.invoke("")
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    Log.d("SpeechRecognizer", "Speech recognized: ${matches[0]}")
                    onSpeechResult?.invoke(matches[0])
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                // Can show real-time transcription here
                val matches =
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    Log.d("SpeechRecognizer", "Partial: ${matches[0]}")
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun setupTextToSpeech() {
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = java.util.Locale.US
                textToSpeech?.setSpeechRate(1.0f) // Normal speed
                textToSpeech?.setPitch(1.0f) // Normal pitch

                // Set utterance progress listener for logging
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        Log.d("TTS", "Started speaking: $utteranceId")
                    }

                    override fun onDone(utteranceId: String?) {
                        Log.d("TTS", "Finished speaking: $utteranceId")
                    }

                    override fun onError(utteranceId: String?) {
                        Log.e("TTS", "TTS error: $utteranceId")
                    }
                })

                isTtsInitialized = true
                Log.d("TTS", "✅ TextToSpeech initialized successfully")
            } else {
                Log.e("TTS", "❌ TextToSpeech initialization failed")
                isTtsInitialized = false
            }
        }
    }

    /**
     * Speak text out loud using TTS (for hands-free operation)
     */
    fun speakText(text: String) {
        if (!isTtsInitialized || textToSpeech == null) {
            Log.w("TTS", "TTS not initialized, cannot speak")
            return
        }

        // Clean up the text for better TTS output
        val cleanText = text
            .replace(Regex("[✅❓⚠️☠️🏆🔥💧]"), "") // Remove emojis
            .replace("ANALYSIS:", "Analysis")
            .replace("DANGER LEVEL:", "Danger level")
            .replace("CATEGORY:", "Category")
            .replace("RECOMMENDATION:", "Recommendation")
            .trim()

        if (cleanText.isNotBlank()) {
            val utteranceId = "tts_${System.currentTimeMillis()}"
            textToSpeech?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            Log.d("TTS", "🔊 Speaking: ${cleanText.take(50)}...")
        }
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault())

            // VAD Simulation: Configure silence detection
            // These parameters help the recognizer automatically stop when user stops speaking
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                1500
            ) // 1.5s silence after speech
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                1000
            ) // 1s partial silence
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                3000
            ) // Minimum 3s listening time

            // Request partial results for real-time feedback
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer?.startListening(intent)
        Log.d("SpeechRecognizer", "🎤 Started listening with VAD parameters")
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        Log.d("MainActivity", "Cleaned up speech recognizer and TTS")
        super.onDestroy()
    }
}

@Composable
fun MainApp(
    isModelDownloaded: Boolean,
    onStartListening: ((String) -> Unit) -> Unit,
    checkMicPermission: () -> Boolean,
    speakText: (String) -> Unit
) {
    val navController = rememberNavController()
    var showOnboarding by remember { mutableStateOf(!isModelDownloaded) }
    val viewModel: ModelLoadingViewModel = viewModel()
    val isModelLoaded by viewModel.isModelLoaded.collectAsState()

    // Update showOnboarding when isModelDownloaded changes
    LaunchedEffect(isModelDownloaded) {
        if (isModelDownloaded) {
            showOnboarding = false
            Log.d("MainActivity", "Model downloaded, hiding onboarding")
        }
    }

    // Show onboarding if model not downloaded
    if (showOnboarding) {
        OnboardingScreen(
            onDownloadComplete = {
                showOnboarding = false
            }
        )
    } else if (!isModelLoaded && !isModelDownloaded) {
        // Model loading starts automatically in ViewModel's init block
        // BUT: Skip splash if model file exists (SDK loading is broken)
        AppSplashScreen(viewModel)
    } else {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val isWikiScreen = currentRoute == NavigationItem.Wiki.route

        Scaffold(
            bottomBar = {
                BottomNavigationBar(navController = navController)
            }
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = NavigationItem.Home.route,
                modifier = if (isWikiScreen)
                    Modifier // No padding on Wiki for full-screen effect
                else
                    Modifier.padding(paddingValues),
                enterTransition = {
                    // Enhanced horizontal slide + fade
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> fullWidth },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeIn(
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    )
                },
                exitTransition = {
                    // Slide out to left + fade
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> -fullWidth / 3 },
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    ) + fadeOut(
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    )
                },
                popEnterTransition = {
                    // Slide in from left + fade when going back
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> -fullWidth / 3 },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ) + fadeIn(
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    )
                },
                popExitTransition = {
                    // Slide out to right + fade when going back
                    slideOutHorizontally(
                        targetOffsetX = { fullWidth -> fullWidth },
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    ) + fadeOut(
                        animationSpec = tween(400, easing = FastOutSlowInEasing)
                    )
                }
            ) {
                composable(NavigationItem.Onboarding.route) {
                    OnboardingScreen(
                        onDownloadComplete = {
                            navController.navigate(NavigationItem.Home.route) {
                                popUpTo(NavigationItem.Onboarding.route) { inclusive = true }
                            }
                        }
                    )
                }
                composable(NavigationItem.Home.route) {
                    HomeScreen(navController = navController)
                }
                composable(NavigationItem.Scanner.route) {
                    CameraFirstScannerScreen(
                        onStartListening = onStartListening,
                        checkMicPermission = checkMicPermission,
                        speakText = speakText
                    )
                }
                composable(NavigationItem.Wiki.route) {
                    WikiScreen()
                }
                composable(NavigationItem.WaterFinder.route) {
                    WaterFinderScreen()
                }
                composable(NavigationItem.Trainer.route) {
                    SurvivalTrainerScreen(navController = navController)
                }
            }
        }
    }
}

// Navigation Items
sealed class NavigationItem(
    val route: String,
    val icon: ImageVector,
    val title: String
) {
    object Onboarding : NavigationItem("onboarding", Icons.Filled.CloudDownload, "Onboarding")
    object Home : NavigationItem("home", Icons.Filled.Home, "Home")
    object Scanner : NavigationItem("scanner", Icons.Filled.Search, "Scanner")
    object Wiki : NavigationItem("wiki", Icons.Filled.MenuBook, "Wiki")
    object WaterFinder : NavigationItem("water_finder", Icons.Filled.WaterDrop, "Water Finder")
    object Trainer : NavigationItem("trainer", Icons.Filled.School, "Trainer")
}

@Composable
fun BottomNavigationBar(navController: NavController) {
    val items = listOf(
        NavigationItem.Home,
        NavigationItem.Scanner,
        NavigationItem.Wiki
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val haptic = LocalHapticFeedback.current

    // Make navigation bar translucent on Wiki screen for full-screen effect
    val isWikiScreen = currentRoute == NavigationItem.Wiki.route

    NavigationBar(
        containerColor = if (isWikiScreen)
            TranslucentDarkGrey.copy(alpha = 0.95f)
        else
            TranslucentDarkGrey,
        tonalElevation = if (isWikiScreen) 0.dp else 8.dp,
        modifier = Modifier.then(
            if (isWikiScreen)
                Modifier.background(Color.Transparent)
            else
                Modifier
        )
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route

            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(if (selected && item == NavigationItem.Scanner) 32.dp else 24.dp)
                    )
                },
                label = {
                    Text(
                        text = item.title.uppercase(),
                        fontSize = if (selected) 13.sp else 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                },
                selected = selected,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = SafetyOrange,
                    selectedTextColor = SafetyOrange,
                    indicatorColor = SafetyOrange.copy(alpha = 0.2f),
                    unselectedIconColor = OffWhite.copy(alpha = 0.6f),
                    unselectedTextColor = OffWhite.copy(alpha = 0.6f)
                )
            )
        }
    }
}

// ============================================
// SPLASH SCREEN WITH LOADING PROGRESS
// ============================================
@Composable
fun AppSplashScreen(viewModel: ModelLoadingViewModel) {
    val progress by viewModel.loadingProgress.collectAsState()
    val message by viewModel.loadingMessage.collectAsState()
    val errorDetails by viewModel.errorDetails.collectAsState()
    val isDownloading by viewModel.isDownloading.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val isModelLoaded by viewModel.isModelLoaded.collectAsState()
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCharcoal),
        contentAlignment = Alignment.Center
    ) {
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center
        ) {
            item {
                // App Logo/Icon
                Icon(
                    imageVector = Icons.Rounded.Eco,
                    contentDescription = "App Logo",
                    modifier = Modifier.size(120.dp),
                    tint = if (errorDetails != null) DangerRed else SafetyOrange
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "SURVIVAL AI",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = OffWhite
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (errorDetails != null) "Initialization Issue" else "Your offline tactical companion",
                    fontSize = 16.sp,
                    color = if (errorDetails != null) DangerRed else OffWhite.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(48.dp))

                // Loading Progress Bar
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (errorDetails != null) DangerRed else BioGreen,
                        trackColor = TranslucentDarkGrey,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = message,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = if (errorDetails != null) DangerRed else BioGreen,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Download Model Button (Show when not loaded, not downloading, and no errors)
            // This keeps the splash screen visible until user makes a choice
            if (!isModelLoaded && !isDownloading && errorDetails == null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassEffect()
                            .background(
                                SafetyOrange.copy(alpha = 0.15f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download",
                                tint = SafetyOrange,
                                modifier = Modifier.size(48.dp)
                            )

                            Text(
                                text = "Download Llama 3.2 3B Model",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = OffWhite,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "High-quality AI for object identification\nModel size: ~2 GB | WiFi recommended",
                                fontSize = 13.sp,
                                color = OffWhite.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.downloadModel()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyOrange
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "DOWNLOAD MODEL",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.continueWithoutModel()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    2.dp,
                                    OffWhite.copy(alpha = 0.3f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = BioGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Continue with Knowledge Base",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = OffWhite
                                )
                            }

                            Text(
                                text = "The app works offline without the model using 40+ curated survival items",
                                fontSize = 11.sp,
                                color = OffWhite.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Downloading Progress (Show when downloading)
            if (isDownloading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassEffect()
                            .background(
                                BioGreen.copy(alpha = 0.15f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(24.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier.size(80.dp),
                                color = BioGreen,
                                strokeWidth = 6.dp,
                            )

                            Text(
                                text = "${(downloadProgress * 100).toInt()}%",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = BioGreen
                            )

                            Text(
                                text = message,
                                fontSize = 14.sp,
                                color = OffWhite,
                                textAlign = TextAlign.Center
                            )

                            LinearProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = BioGreen,
                                trackColor = TranslucentDarkGrey,
                            )

                            Text(
                                text = "Please keep the app in foreground during download",
                                fontSize = 11.sp,
                                color = OffWhite.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Error Details Card
            if (errorDetails != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFEBEE)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Error,
                                    contentDescription = "Error",
                                    tint = Color(0xFFD32F2F),
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "Error Details",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD32F2F)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            HorizontalDivider(color = Color(0xFFEF5350).copy(alpha = 0.3f))

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = errorDetails!!,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFF424242),
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Retry Button
                item {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.retryModelLoad()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retry",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Retry Model Load",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Continue Anyway Button
                item {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            // Skip model loading and continue to app
                            viewModel.retryModelLoad() // This will set isModelLoaded to true after timeout
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Continue",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue Without AI",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                // Loading animation (only if no error)
                item {
                    if (progress > 0f && progress < 1f) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 4.dp
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

// ============================================
// HOME SCREEN
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Eco,
                                contentDescription = null,
                                tint = SafetyOrange,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "SURVIVAL AI",
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = OffWhite
                            )
                        }
                        Text(
                            text = "Your offline survival companion",
                            fontSize = 14.sp,
                            color = OffWhite.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Normal
                        )
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = DeepCharcoal,
                    scrolledContainerColor = TranslucentDarkGrey
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // Welcome Message
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassEffect()
                        .background(
                            BioGreen.copy(alpha = 0.15f),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = BioGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DEMO MODE ACTIVE",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = BioGreen
                            )
                            Text(
                                text = "AI responses use mock data for demonstration purposes",
                                fontSize = 13.sp,
                                color = OffWhite.copy(alpha = 0.8f),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // Stories-style Quick Actions
            item {
                Text(
                    text = "EMERGENCY TOOLS",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = SafetyOrange,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "Access critical survival tools instantly",
                    fontSize = 14.sp,
                    color = OffWhite.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                QuickActionsRow(navController = navController)
            }

            // Survival Tip of the Day Card
            item {
                Text(
                    text = "SURVIVAL KNOWLEDGE",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = SafetyOrange,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "Essential tips for wilderness survival",
                    fontSize = 14.sp,
                    color = OffWhite.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                SurvivalTipCard()
            }

            // Survival Trainer Feature
            item {
                Text(
                    text = "SURVIVAL TRAINING",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = SafetyOrange,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "Test your knowledge with interactive quizzes",
                    fontSize = 14.sp,
                    color = OffWhite.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                SurvivalTrainerCard(navController = navController)
            }

            // App Features Overview
            item {
                Text(
                    text = "APP FEATURES",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = SafetyOrange,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                AppFeaturesCards()
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
fun QuickActionsRow(navController: NavController) {
    val context = LocalContext.current
    val hardwareManager = remember { HardwareManager(context) }
    val coroutineScope = rememberCoroutineScope()

    var showFlashlightDialog by remember { mutableStateOf(false) }
    var showCompassDialog by remember { mutableStateOf(false) }
    var showGPSDialog by remember { mutableStateOf(false) }

    val quickActions = listOf(
        QuickAction("SOS", Icons.Default.Warning, Color(0xFFEF5350)) {
            showFlashlightDialog = true  // Opens SOS dialog
        },
        QuickAction("Compass", Icons.Default.Explore, Color(0xFF42A5F5)) {
            showCompassDialog = true
        },
        QuickAction("GPS", Icons.Default.MyLocation, Color(0xFF9575CD)) {
            showGPSDialog = true
        },
        QuickAction("Water\nFinder", Icons.Default.WaterDrop, Color(0xFF00BCD4)) {
            navController.navigate(NavigationItem.WaterFinder.route)
        }
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(quickActions) { action ->
            QuickActionItem(action)
        }
    }

    // Dialogs
    if (showFlashlightDialog) {
        FlashlightDialog(
            hardwareManager = hardwareManager,
            coroutineScope = coroutineScope,
            onDismiss = { showFlashlightDialog = false }
        )
    }

    if (showCompassDialog) {
        CompassDialog(
            hardwareManager = hardwareManager,
            onDismiss = { showCompassDialog = false }
        )
    }

    if (showGPSDialog) {
        GPSDialog(
            hardwareManager = hardwareManager,
            onDismiss = { showGPSDialog = false }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            hardwareManager.cleanup()
        }
    }
}

data class QuickAction(
    val name: String, val icon: ImageVector, val color: Color,
    val onClick: () -> Unit = {}
)

@Composable
fun QuickActionItem(action: QuickAction) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isPressed) 0.9f else 1f)
    val haptic = LocalHapticFeedback.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(80.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .scale(scale)
                .glassEffect()
                .background(
                    action.color.copy(alpha = 0.15f),
                    CircleShape
                )
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isPressed = true
                    action.onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.name,
                tint = action.color,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = action.name,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 14.sp
        )
    }
}

@Composable
fun SurvivalTipCard() {
    val tips = remember {
        listOf(
            "The Rule of 3: You can survive 3 minutes without air, 3 hours without shelter (in harsh weather), 3 days without water, 3 weeks without food.",
            "Always carry a whistle. Three short blasts is the universal distress signal and can be heard much farther than shouting.",
            "In survival situations, stay calm. Panic is your biggest enemy. S.T.O.P: Sit, Think, Observe, Plan.",
            "Build your shelter near water, but not too close. Flash floods can occur without warning.",
            "Boil water for at least 1 minute to kill most pathogens. At high altitudes, boil for 3 minutes."
        )
    }
    var currentTipIndex by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassEffect()
            .background(
                TranslucentDarkGrey.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            SafetyOrange.copy(alpha = 0.3f),
                            CircleShape
                        )
                        .border(
                            1.dp,
                            SafetyOrange.copy(alpha = 0.5f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Tip",
                        tint = SafetyOrange,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column {
                    Text(
                        text = "SURVIVAL TIP",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = OffWhite
                    )
                    Text(
                        text = "Tip ${currentTipIndex + 1} of ${tips.size}",
                        fontSize = 13.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = OffWhite.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = tips[currentTipIndex],
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = OffWhite.copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Indicator dots
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(tips.size) { index ->
                        Box(
                            modifier = Modifier
                                .size(if (index == currentTipIndex) 8.dp else 6.dp)
                                .background(
                                    if (index == currentTipIndex)
                                        SafetyOrange
                                    else
                                        Color.White.copy(alpha = 0.3f),
                                    CircleShape
                                )
                        )
                    }
                }

                // Next button
                TextButton(
                    onClick = {
                        currentTipIndex = (currentTipIndex + 1) % tips.size
                    }
                ) {
                    Text(
                        text = "NEXT TIP",
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = SafetyOrange
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Next",
                        tint = SafetyOrange,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SurvivalTrainerCard(navController: NavController) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassEffect()
            .background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    colors = listOf(
                        SafetyOrange.copy(alpha = 0.3f),
                        BioGreen.copy(alpha = 0.3f)
                    )
                ),
                RoundedCornerShape(16.dp)
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                navController.navigate(NavigationItem.Trainer.route)
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            SafetyOrange.copy(alpha = 0.3f),
                            CircleShape
                        )
                        .border(
                            2.dp,
                            SafetyOrange.copy(alpha = 0.6f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = "Trainer",
                        tint = SafetyOrange,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SURVIVAL TRAINER",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = OffWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Quiz yourself on survival skills",
                        fontSize = 14.sp,
                        color = OffWhite.copy(alpha = 0.8f),
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Whatshot,
                            contentDescription = "Streak",
                            tint = SafetyOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Build your streak",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = SafetyOrange
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "XP",
                            tint = BioGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Earn XP",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = BioGreen
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = "Go",
                tint = SafetyOrange,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun AppFeaturesCards() {
    val features = listOf(
        Triple(
            Icons.Default.Search,
            "AI SCANNER",
            "Point camera at objects for instant AI identification and safety analysis"
        ),
        Triple(
            Icons.Rounded.MenuBook,
            "SURVIVAL WIKI",
            "Browse essential survival knowledge with interactive AI chat"
        ),
        Triple(
            Icons.Default.Explore,
            "EMERGENCY TOOLS",
            "Access flashlight, SOS signal, compass, and GPS location"
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        features.forEach { (icon, title, description) ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassEffect()
                    .background(
                        TranslucentDarkGrey.copy(alpha = 0.5f),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SafetyOrange.copy(alpha = 0.2f))
                            .border(
                                1.dp,
                                SafetyOrange.copy(alpha = 0.4f),
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = SafetyOrange,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 16.sp,
                            color = OffWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = description,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = OffWhite.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

// ============================================
// Detected Object Data Class
// ============================================
data class DetectedObjectInfo(
    val label: String,
    val confidence: Float,
    val trackingId: Int?
)

// ============================================
// LLM Analysis Result Data Classes
// ============================================
data class SpeciesAnalysis(
    val speciesName: String,
    val safetyLevel: SafetyLevel,
    val isEdible: Boolean,
    val medicinalProperties: String,
    val warningSigns: String,
    val rawResponse: String
)

enum class SafetyLevel(val displayName: String, val color: Color) {
    EDIBLE("EDIBLE", Color(0xFF00E676)), // Bio-Luminescent Green
    CAUTION("CAUTION", Color(0xFFFFC107)), // Caution Yellow
    TOXIC("TOXIC", Color(0xFFFF1744)), // Danger Red
    UNKNOWN("UNKNOWN", Color(0xFF9E9E9E))
}

// ============================================
// Chat Message Data Class for Scanner
// ============================================
data class ScannerChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

// ============================================
// Scanner ViewModel
// ============================================
class ScannerViewModel(application: Application) : AndroidViewModel(application) {
    private val _analysisResult = MutableStateFlow<SpeciesAnalysis?>(null)
    val analysisResult: StateFlow<SpeciesAnalysis?> = _analysisResult

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing

    // Chat history for conversational interface
    private val _chatHistory = MutableStateFlow<List<ScannerChatMessage>>(emptyList())
    val chatHistory: StateFlow<List<ScannerChatMessage>> = _chatHistory

    // Search query state for text input binding
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private var originalQuery: String = ""
    private var refinementDetails: String = ""

    // Initialize SurvivalBrain helper
    private val survivalBrain = SurvivalBrain()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearSearchQuery() {
        _searchQuery.value = ""
    }

    fun analyzeObject(query: String) {
        originalQuery = query
        refinementDetails = ""

        // Add user message to chat history with smart labeling
        val professionalLabel = getProfessionalLabel(query)
        val userMessage = "Scanned: $professionalLabel"
        _chatHistory.value = _chatHistory.value + ScannerChatMessage(userMessage, isUser = true)

        performAnalysis(query, null)
    }

    // Smart labeling for generic detections
    private fun getProfessionalLabel(label: String): String {
        return when (label.lowercase()) {
            "food" -> "Potential Resource (Food)"
            "home good", "home goods" -> "Utility Item"
            "object" -> "Unidentified Object"
            "item" -> "Field Item"
            "product" -> "Supply"
            "thing" -> "Unknown Resource"
            else -> label
        }
    }

    fun analyzeObjectWithQuestion(objectLabel: String, userQuestion: String) {
        originalQuery = objectLabel
        refinementDetails = ""

        // Add user message to chat history
        val userMessage = if (objectLabel.isNotBlank() && objectLabel != "Unknown Object") {
            "About '$objectLabel': $userQuestion"
        } else {
            userQuestion
        }
        _chatHistory.value = _chatHistory.value + ScannerChatMessage(userMessage, isUser = true)

        performAnalysisWithQuestion(objectLabel, userQuestion)
    }

    fun refineAnalysis(visualDetails: String) {
        refinementDetails = visualDetails

        // Add user refinement to chat history
        val userMessage = "Additional details: $visualDetails"
        _chatHistory.value = _chatHistory.value + ScannerChatMessage(userMessage, isUser = true)

        performRefinedAnalysis(originalQuery, visualDetails)
    }

    fun clearChat() {
        _chatHistory.value = emptyList()
        _analysisResult.value = null
    }

    private fun performAnalysis(query: String, visualDetails: String?) {
        viewModelScope.launch {
            _isAnalyzing.value = true

            try {
                // 🏆 HACKATHON REQUIREMENT: Use Structured JSON Output
                Log.d("ScannerViewModel", "🏆 Using generateSurvivalJSON for '$query'")

                survivalBrain.generateSurvivalJSON(query) { structuredResult ->
                    // Convert SurvivalResult to SpeciesAnalysis for UI compatibility
                    val analysis = convertToSpeciesAnalysis(query, structuredResult)
                    _analysisResult.value = analysis

                    // Generate detailed explanation from structured data
                    val detailedResponse = generateDetailedResponse(query, structuredResult)

                    // Add AI response to chat history
                    _chatHistory.value =
                        _chatHistory.value + ScannerChatMessage(detailedResponse, isUser = false)

                    Log.i(
                        "ScannerViewModel",
                        "✅ Structured JSON processed: ${structuredResult.dangerLevel}"
                    )
                }

            } catch (e: Exception) {
                // Fallback analysis if everything fails
                Log.e("ScannerViewModel", "❌ Analysis error: ${e.message}", e)
                val errorMessage = "Unable to analyze at this time. ${e.message ?: "Error"}"
                _chatHistory.value =
                    _chatHistory.value + ScannerChatMessage(errorMessage, isUser = false)

                _analysisResult.value = SpeciesAnalysis(
                    speciesName = query,
                    safetyLevel = SafetyLevel.UNKNOWN,
                    isEdible = false,
                    medicinalProperties = "Unable to analyze at this time.",
                    warningSigns = "Please consult a field guide or expert.",
                    rawResponse = e.message ?: "Error"
                )
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    /**
     * Convert SurvivalResult (structured JSON) to SpeciesAnalysis (UI format)
     */
    private fun convertToSpeciesAnalysis(
        query: String,
        structuredResult: SurvivalResult
    ): SpeciesAnalysis {
        // Map DangerLevel to SafetyLevel
        val safetyLevel = when (structuredResult.dangerLevel) {
            SurvivalResult.DangerLevel.SAFE -> SafetyLevel.EDIBLE
            SurvivalResult.DangerLevel.CAUTION -> SafetyLevel.CAUTION
            SurvivalResult.DangerLevel.DEADLY -> SafetyLevel.TOXIC
            SurvivalResult.DangerLevel.UNKNOWN -> SafetyLevel.UNKNOWN
        }

        // Determine if edible based on danger level and category
        val isEdible = structuredResult.dangerLevel == SurvivalResult.DangerLevel.SAFE &&
                structuredResult.category == SurvivalResult.Category.RESOURCE

        // Generate medicinal properties based on category
        val medicinalProperties = when {
            structuredResult.category == SurvivalResult.Category.RESOURCE &&
                    structuredResult.dangerLevel == SurvivalResult.DangerLevel.SAFE ->
                "Potential survival resource. ${structuredResult.action}"

            structuredResult.category == SurvivalResult.Category.HAZARD ->
                "Not for consumption. Avoid contact."

            else -> "Unknown properties. Exercise extreme caution."
        }

        // Generate warning signs
        val warningSigns = when (structuredResult.dangerLevel) {
            SurvivalResult.DangerLevel.DEADLY ->
                "⚠️ DANGER: Do not touch or consume. Potentially fatal."

            SurvivalResult.DangerLevel.CAUTION ->
                "⚠️ CAUTION: Verify identification before use."

            SurvivalResult.DangerLevel.SAFE ->
                "✅ SAFE: ${structuredResult.action}"

            SurvivalResult.DangerLevel.UNKNOWN ->
                "❓ UNKNOWN: Positive identification required."
        }

        return SpeciesAnalysis(
            speciesName = query,
            safetyLevel = safetyLevel,
            isEdible = isEdible,
            medicinalProperties = medicinalProperties,
            warningSigns = warningSigns,
            rawResponse = structuredResult.rawJSON
        )
    }

    /**
     * Generate detailed human-readable response from structured JSON
     */
    private fun generateDetailedResponse(query: String, result: SurvivalResult): String {
        val emoji = when (result.dangerLevel) {
            SurvivalResult.DangerLevel.SAFE -> "✅"
            SurvivalResult.DangerLevel.CAUTION -> "⚠️"
            SurvivalResult.DangerLevel.DEADLY -> "☠️"
            SurvivalResult.DangerLevel.UNKNOWN -> "❓"
        }

        return """$emoji ANALYSIS: $query
        
DANGER LEVEL: ${result.dangerLevel.name}
CATEGORY: ${result.category.name}
RECOMMENDATION: ${result.action}

${
            when (result.dangerLevel) {
                SurvivalResult.DangerLevel.SAFE ->
                    "This item appears safe for survival use. However, always verify identification through multiple sources."

                SurvivalResult.DangerLevel.CAUTION ->
                    "Exercise caution with this item. Proper identification is critical before any use."

                SurvivalResult.DangerLevel.DEADLY ->
                    "EXTREME DANGER: This item may be toxic or hazardous. Do not touch or consume under any circumstances."

                SurvivalResult.DangerLevel.UNKNOWN ->
                    "Insufficient data for safety assessment. Treat as potentially dangerous until properly identified."
            }
        }

${
            if (result.rawJSON.contains("mock_fallback")) {
                "Note: This analysis uses offline knowledge base (AI model unavailable)."
            } else {
                "Analysis generated using on-device AI model."
            }
        }"""
    }

    private fun performRefinedAnalysis(query: String, visualDetails: String) {
        viewModelScope.launch {
            _isAnalyzing.value = true

            try {
                // Use SurvivalBrain for refined analysis
                val response = survivalBrain.refineAnalysis(query, visualDetails)

                // Add AI response to chat history
                _chatHistory.value =
                    _chatHistory.value + ScannerChatMessage(response, isUser = false)

                // Check if model is offline
                if (response.startsWith("System Offline")) {
                    _analysisResult.value = SpeciesAnalysis(
                        speciesName = query,
                        safetyLevel = SafetyLevel.UNKNOWN,
                        isEdible = false,
                        medicinalProperties = "Model not initialized",
                        warningSigns = "AI analysis unavailable",
                        rawResponse = response
                    )
                } else {
                    val analysis = parseResponse(query, response)
                    _analysisResult.value = analysis
                }

            } catch (e: Exception) {
                // Fallback analysis if LLM fails
                val errorMessage = "Unable to analyze at this time. ${e.message ?: "Error"}"
                _chatHistory.value =
                    _chatHistory.value + ScannerChatMessage(errorMessage, isUser = false)

                _analysisResult.value = SpeciesAnalysis(
                    speciesName = query,
                    safetyLevel = SafetyLevel.UNKNOWN,
                    isEdible = false,
                    medicinalProperties = "Unable to analyze at this time.",
                    warningSigns = "Please consult a field guide or expert.",
                    rawResponse = e.message ?: "Error"
                )
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    private fun performAnalysisWithQuestion(objectLabel: String, userQuestion: String) {
        viewModelScope.launch {
            _isAnalyzing.value = true

            try {
                // Use SurvivalBrain with user question
                val response = survivalBrain.analyzeTarget(objectLabel, userQuestion)

                // Add AI response to chat history
                _chatHistory.value =
                    _chatHistory.value + ScannerChatMessage(response, isUser = false)

                // Check if model is offline
                if (response.startsWith("System Offline")) {
                    _analysisResult.value = SpeciesAnalysis(
                        speciesName = objectLabel,
                        safetyLevel = SafetyLevel.UNKNOWN,
                        isEdible = false,
                        medicinalProperties = "Model not initialized",
                        warningSigns = "AI analysis unavailable",
                        rawResponse = response
                    )
                } else {
                    val analysis = parseResponse(objectLabel, response)
                    _analysisResult.value = analysis
                }

            } catch (e: Exception) {
                // Fallback analysis if LLM fails
                val errorMessage = "Unable to analyze at this time. ${e.message ?: "Error"}"
                _chatHistory.value =
                    _chatHistory.value + ScannerChatMessage(errorMessage, isUser = false)

                _analysisResult.value = SpeciesAnalysis(
                    speciesName = objectLabel,
                    safetyLevel = SafetyLevel.UNKNOWN,
                    isEdible = false,
                    medicinalProperties = "Unable to analyze at this time.",
                    warningSigns = "Please consult a field guide or expert.",
                    rawResponse = e.message ?: "Error"
                )
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    private fun constructPrompt(query: String, visualDetails: String? = null): String {
        val basePrompt = if (visualDetails.isNullOrBlank()) {
            // Simple 3-bullet point prompt for initial detection
            """I have found a $query in the wild. Identify common species it might be and tell me if it is safe/edible.

Output 3 bullet points:
• Species identification (most likely match)
• Safety status (edible/toxic/caution) with brief reason
• Key survival tip or warning"""
        } else {
            // Detailed prompt when user adds visual details
            """System: You are a survival expert analyzing objects in the wilderness.

I have detected a $query. The user adds these visual details: $visualDetails

Re-evaluate the species and provide detailed analysis:
1. Is it Edible/Safe?
2. Key Medicinal Properties
3. Warning Signs

Output valid JSON in this exact format:
{
  "species_name": "Common name of the species",
  "safety_level": "edible" or "caution" or "toxic",
  "is_edible": true or false,
  "medicinal_properties": "Brief description of medicinal uses",
  "warning_signs": "Any dangers or look-alikes to avoid"
}

Respond with ONLY the JSON, no additional text."""
        }

        return basePrompt
    }

    private fun parseResponse(query: String, response: String): SpeciesAnalysis {
        return try {
            // Try to extract JSON from response (for refined analysis)
            val jsonStart = response.indexOf("{")
            val jsonEnd = response.lastIndexOf("}") + 1

            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                val jsonString = response.substring(jsonStart, jsonEnd)

                // Simple manual JSON parsing
                val speciesName = extractJsonValue(jsonString, "species_name") ?: query
                val safetyLevelStr =
                    extractJsonValue(jsonString, "safety_level")?.lowercase() ?: "unknown"
                val isEdibleStr = extractJsonValue(jsonString, "is_edible")?.lowercase() ?: "false"
                val medicinalProps =
                    extractJsonValue(jsonString, "medicinal_properties") ?: "No data available"
                val warnings = extractJsonValue(jsonString, "warning_signs") ?: "Exercise caution"

                val safetyLevel = when (safetyLevelStr) {
                    "edible" -> SafetyLevel.EDIBLE
                    "caution" -> SafetyLevel.CAUTION
                    "toxic" -> SafetyLevel.TOXIC
                    else -> SafetyLevel.UNKNOWN
                }

                SpeciesAnalysis(
                    speciesName = speciesName,
                    safetyLevel = safetyLevel,
                    isEdible = isEdibleStr == "true",
                    medicinalProperties = medicinalProps,
                    warningSigns = warnings,
                    rawResponse = response
                )
            } else {
                // Parse bullet point response (for simple detection)
                parseBulletPointResponse(query, response)
            }
        } catch (e: Exception) {
            // If parsing fails, create fallback response
            SpeciesAnalysis(
                speciesName = query,
                safetyLevel = SafetyLevel.UNKNOWN,
                isEdible = false,
                medicinalProperties = "Unable to analyze at this time.",
                warningSigns = "Exercise caution with unknown items.",
                rawResponse = response
            )
        }
    }

    private fun parseBulletPointResponse(query: String, response: String): SpeciesAnalysis {
        // Extract bullet points from response
        val lines = response.lines().filter {
            it.trim().startsWith("•") || it.trim().startsWith("-") || it.trim()
                .matches(Regex("^\\d+\\..*"))
        }

        // Try to extract species name from first bullet
        val speciesName = if (lines.isNotEmpty()) {
            lines[0].replace(Regex("^[•\\-\\d.]+\\s*"), "").split(":").firstOrNull()?.trim()
                ?: query
        } else {
            query
        }

        // Determine safety level from response text
        val safetyLevel = when {
            response.contains("edible", ignoreCase = true) &&
                    !response.contains("not edible", ignoreCase = true) -> SafetyLevel.EDIBLE

            response.contains("toxic", ignoreCase = true) ||
                    response.contains("poisonous", ignoreCase = true) -> SafetyLevel.TOXIC

            response.contains("caution", ignoreCase = true) -> SafetyLevel.CAUTION
            else -> SafetyLevel.UNKNOWN
        }

        // Extract medicinal/properties info (second bullet typically)
        val medicinalProps = if (lines.size > 1) {
            lines[1].replace(Regex("^[•\\-\\d.]+\\s*"), "").trim()
        } else {
            "See full analysis for details."
        }

        // Extract warnings (third bullet typically)
        val warnings = if (lines.size > 2) {
            lines[2].replace(Regex("^[•\\-\\d.]+\\s*"), "").trim()
        } else {
            "Always verify identification before use."
        }

        return SpeciesAnalysis(
            speciesName = speciesName,
            safetyLevel = safetyLevel,
            isEdible = safetyLevel == SafetyLevel.EDIBLE,
            medicinalProperties = medicinalProps,
            warningSigns = warnings,
            rawResponse = response
        )
    }

    private fun extractJsonValue(json: String, key: String): String? {
        val pattern = """"$key"\s*:\s*"([^"]*)"""".toRegex()
        val match = pattern.find(json)
        return match?.groupValues?.getOrNull(1)
    }

    private fun parseTextResponse(query: String, response: String): SpeciesAnalysis {
        val safetyLevel = when {
            response.contains("edible", ignoreCase = true) &&
                    !response.contains("not edible", ignoreCase = true) -> SafetyLevel.EDIBLE

            response.contains("toxic", ignoreCase = true) ||
                    response.contains("poisonous", ignoreCase = true) -> SafetyLevel.TOXIC

            response.contains("caution", ignoreCase = true) -> SafetyLevel.CAUTION
            else -> SafetyLevel.UNKNOWN
        }

        return SpeciesAnalysis(
            speciesName = extractSpeciesName(response) ?: query,
            safetyLevel = safetyLevel,
            isEdible = response.contains("edible", ignoreCase = true),
            medicinalProperties = extractMedicinalInfo(response),
            warningSigns = extractWarningInfo(response),
            rawResponse = response
        )
    }

    private fun extractSpeciesName(text: String): String? {
        val patterns = listOf(
            """species[:\s]+([A-Z][a-zA-Z\s]+)""".toRegex(),
            """Likely[:\s]+([A-Z][a-zA-Z\s]+)""".toRegex(),
            """identified as[:\s]+([A-Z][a-zA-Z\s]+)""".toRegex()
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                return match.groupValues[1].trim()
            }
        }
        return null
    }

    private fun extractMedicinalInfo(text: String): String {
        val keywords = listOf("medicinal", "medicine", "properties", "uses", "healing")
        val sentences = text.split(". ")

        val relevantSentences = sentences.filter { sentence ->
            keywords.any { keyword -> sentence.contains(keyword, ignoreCase = true) }
        }

        return if (relevantSentences.isNotEmpty()) {
            relevantSentences.joinToString(". ").take(200) + "..."
        } else {
            "No specific medicinal information available."
        }
    }

    private fun extractWarningInfo(text: String): String {
        val keywords = listOf("warning", "caution", "danger", "toxic", "avoid", "poisonous")
        val sentences = text.split(". ")

        val relevantSentences = sentences.filter { sentence ->
            keywords.any { keyword -> sentence.contains(keyword, ignoreCase = true) }
        }

        return if (relevantSentences.isNotEmpty()) {
            relevantSentences.joinToString(". ").take(200) + "..."
        } else {
            "Always verify identification before consumption."
        }
    }

    fun clearAnalysis() {
        _analysisResult.value = null
    }
}

// ============================================
// SCANNING LINE ANIMATION
// ============================================
@Composable
fun ScanningLineAnimation() {
    val infiniteTransition = rememberInfiniteTransition(label = "scanning")

    // Animate Y position from 0% to 100% of screen height
    val offsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLineY"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxHeight = constraints.maxHeight.toFloat()

        // Scanning line with glow effect
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .offset(y = (offsetY * maxHeight).dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            BioGreen.copy(alpha = 0.8f),
                            BioGreen,
                            BioGreen.copy(alpha = 0.8f),
                            Color.Transparent
                        )
                    )
                )
                .shadow(
                    elevation = 8.dp,
                    spotColor = BioGreen,
                    ambientColor = BioGreen
                )
        )

        // Secondary glow line (wider, more transparent)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .offset(y = (offsetY * maxHeight).dp - 8.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            BioGreen.copy(alpha = 0.1f),
                            BioGreen.copy(alpha = 0.2f),
                            BioGreen.copy(alpha = 0.1f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

// ============================================
// CAMERA-FIRST SCANNER SCREEN (Google Lens Style)
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraFirstScannerScreen(
    onStartListening: ((String) -> Unit) -> Unit,
    checkMicPermission: () -> Boolean,
    speakText: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewModel: ScannerViewModel = viewModel()

    // STATE BINDING: Bind searchQuery to ViewModel
    val searchQuery by viewModel.searchQuery.collectAsState()
    var isBottomSheetVisible by remember { mutableStateOf(false) }
    var detectedObject by remember { mutableStateOf<DetectedObjectInfo?>(null) }
    var showRefineDialog by remember { mutableStateOf(false) }
    var showNoDetectionMessage by remember { mutableStateOf(false) }
    var isListeningForVoice by remember { mutableStateOf(false) }
    var showStatusDetails by remember { mutableStateOf(false) }

    val analysisResult by viewModel.analysisResult.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()
    val chatHistory by viewModel.chatHistory.collectAsState()
    val haptic = LocalHapticFeedback.current

    // Get model status for debugging
    val modelStatus by ModelLoadingViewModel.getGlobalStatus().collectAsState()

    // Auto-hide "no detection" message after 2 seconds
    LaunchedEffect(showNoDetectionMessage) {
        if (showNoDetectionMessage) {
            kotlinx.coroutines.delay(2000)
            showNoDetectionMessage = false
        }
    }

    // 🔊 AUTO-READ (TTS): Speak AI responses out loud for hands-free operation
    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            val latestMessage = chatHistory.last()
            // Only speak AI messages (not user messages)
            if (!latestMessage.isUser) {
                // Extract key information to speak (first 200 characters for brevity)
                val textToSpeak = if (latestMessage.text.length > 200) {
                    latestMessage.text.take(200) + "... See screen for more details."
                } else {
                    latestMessage.text
                }

                kotlinx.coroutines.delay(300) // Small delay to let UI update first
                speakText(textToSpeak)
                Log.d("Scanner", "🔊 Auto-speaking AI response via TTS")
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen Camera Preview with Object Detection
        CameraPreview(
            modifier = Modifier.fillMaxSize(),
            onObjectDetected = { objectInfo ->
                detectedObject = objectInfo
            }
        )
        
        // Scanning Line Animation
        ScanningLineAnimation()

        // Top Search Bar (Floating & Translucent with Voice) - "Ask AI" Feature
        FloatingSearchBarWithVoice(
            query = searchQuery,
            onQueryChange = { viewModel.updateSearchQuery(it) },
            onSearch = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (searchQuery.isNotBlank()) {
                    // Ask AI feature: Use detected object if available, otherwise query directly
                    if (detectedObject != null) {
                        // User asking question about detected object
                        viewModel.analyzeObjectWithQuestion(
                            objectLabel = detectedObject!!.label,
                            userQuestion = searchQuery
                        )
                    } else {
                        // User asking general question or identifying unknown object
                        viewModel.analyzeObject(searchQuery)
                    }
                    isBottomSheetVisible = true
                    // Keep text visible for reference
                }
            },
            onMicClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                // Check microphone permission
                if (!checkMicPermission()) {
                    Toast.makeText(
                        context,
                        "Microphone permission is required for voice input",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@FloatingSearchBarWithVoice
                }

                isListeningForVoice = true
                onStartListening { spokenText ->
                    isListeningForVoice = false
                    if (spokenText.isNotBlank()) {
                        // MICROPHONE FIX: Immediately update searchQuery to show spoken text
                        viewModel.updateSearchQuery(spokenText)

                        // Voice Ask AI feature
                        if (detectedObject != null) {
                            // User asking question about detected object via voice
                            viewModel.analyzeObjectWithQuestion(
                                objectLabel = detectedObject!!.label,
                                userQuestion = spokenText
                            )
                        } else {
                            // User asking general question via voice
                            viewModel.analyzeObject(spokenText)
                        }
                        isBottomSheetVisible = true
                    }
                }
            },
            isListening = isListeningForVoice,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
        )

        // Voice Listening Overlay
        AnimatedVisibility(
            visible = isListeningForVoice,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 100.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "voiceAnim")
                    val scale by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.3f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(800, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "voiceScale"
                    )

                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Listening",
                        tint = Color.White,
                        modifier = Modifier
                            .size(64.dp)
                            .scale(scale)
                    )

                    Text(
                        text = "Listening...",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Speak now",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 14.sp
                    )
                }
            }
        }

        // HUD Overlay with Dynamic Frame and Scanning Text
        HUDOverlay(
            modifier = Modifier.fillMaxSize(),
            detectedObject = detectedObject,
            isAnalyzing = isAnalyzing,
            analysisResult = analysisResult
        )

        // Scanning Status Indicator (when no object detected)
        AnimatedVisibility(
            visible = detectedObject == null && !isBottomSheetVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 320.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Point at object to identify",
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // No Detection Warning Message
        AnimatedVisibility(
            visible = showNoDetectionMessage,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFF9800)
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Point camera at an object first",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Detection Chip (Shows when object is detected)
        AnimatedVisibility(
            visible = detectedObject != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp)
        ) {
            detectedObject?.let { obj ->
                DetectionChip(
                    label = obj.label,
                    confidence = obj.confidence
                )
            }
        }

        // Analyze Details Button (Shows when object is locked)
        AnimatedVisibility(
            visible = detectedObject != null && !isAnalyzing,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
        ) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    detectedObject?.let { obj ->
                        viewModel.analyzeObject(obj.label)
                    }
                    isBottomSheetVisible = true
                },
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyOrange
                ),
                shape = RoundedCornerShape(28.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 8.dp,
                    pressedElevation = 12.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ANALYZE DETAILS",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }

        // Model Status Banner at Bottom (above scan button)
        AnimatedVisibility(
            visible = modelStatus.contains("Offline") || modelStatus.contains("ERROR") || showStatusDetails,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        modelStatus.contains("ERROR") || modelStatus.contains("CRITICAL") ->
                            Color(0xFFFF5722).copy(alpha = 0.95f)

                        modelStatus.contains("Offline") ->
                            Color(0xFFFF9800).copy(alpha = 0.95f)

                        else ->
                            Color(0xFF4CAF50).copy(alpha = 0.95f)
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .clickable { showStatusDetails = !showStatusDetails }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            modelStatus.contains("ERROR") || modelStatus.contains("CRITICAL") ->
                                Icons.Default.Error

                            modelStatus.contains("Offline") ->
                                Icons.Default.Warning

                            else ->
                                Icons.Default.CheckCircle
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )

                    Text(
                        text = modelStatus.take(100),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = if (showStatusDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle details",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Capture/Scan Button at Bottom Center
        FloatingActionButton(
            onClick = {
                // Strong haptic feedback for main scan action
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                if (detectedObject != null) {
                    // Capture current detected object and trigger AI analysis
                    detectedObject?.let { obj ->
                        viewModel.analyzeObject(obj.label)
                        isBottomSheetVisible = true
                    }
                } else {
                    // Show message to point camera at object
                    showNoDetectionMessage = true
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .size(72.dp),
            containerColor = if (detectedObject != null)
                MaterialTheme.colorScheme.primary
            else
                MaterialTheme.colorScheme.surfaceVariant,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 8.dp,
                pressedElevation = 12.dp
            )
        ) {
            if (isAnalyzing) {
                // Show spinner when analyzing
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    color = Color.White,
                    strokeWidth = 3.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Scan",
                    modifier = Modifier.size(32.dp),
                    tint = if (detectedObject != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Full-screen loading overlay when analyzing
        AnimatedVisibility(
            visible = isAnalyzing && isBottomSheetVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(64.dp),
                        strokeWidth = 6.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "AI is analyzing...",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Identifying species and safety",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Results Bottom Sheet (Chat Interface)
        AnimatedVisibility(
            visible = isBottomSheetVisible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ResultsBottomSheet(
                detectedObject = detectedObject,
                chatHistory = chatHistory,
                isAnalyzing = isAnalyzing,
                onDismiss = {
                    isBottomSheetVisible = false
                    viewModel.clearChat()
                },
                onRefine = {
                    showRefineDialog = true
                }
            )
        }

    }

    // Refine Dialog
    if (showRefineDialog) {
        RefineDetailsDialog(
            onDismiss = { showRefineDialog = false },
            onConfirm = { visualDetails ->
                viewModel.refineAnalysis(visualDetails)
                showRefineDialog = false
            }
        )
    }
}

// ============================================
// Camera Preview Component with ML Kit Object Detection
// ============================================
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onObjectDetected: (DetectedObjectInfo?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                // Preview use case
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                // Image analysis use case for ML Kit Image Labeling
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(
                            Executors.newSingleThreadExecutor(),
                            ImageLabelingAnalyzer(
                                onObjectDetected = onObjectDetected
                            )
                        )
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = modifier
    )
}

// ============================================
// ML Kit Image Labeling Analyzer
// ============================================
class ImageLabelingAnalyzer(
    private val onObjectDetected: (DetectedObjectInfo?) -> Unit
) : ImageAnalysis.Analyzer {

    // Use default Image Labeling options for better general object recognition
    private val options = ImageLabelerOptions.Builder()
        .setConfidenceThreshold(0.5f) // Lower threshold for detection, we'll filter later
        .build()

    private val imageLabeler = ImageLabeling.getClient(options)
    private var lastDetectionTime = 0L
    private val detectionInterval = 500L // Detect every 500ms to reduce processing load
    private var currentLabel: String? = null
    private var currentConfidence: Float = 0f

    @androidx.camera.core.ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val currentTime = System.currentTimeMillis()

        // Throttle detections
        if (currentTime - lastDetectionTime < detectionInterval) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees
            )

            imageLabeler.process(image)
                .addOnSuccessListener { labels ->
                    lastDetectionTime = currentTime

                    // Get the label with highest confidence
                    val bestLabel = labels.maxByOrNull { it.confidence }

                    if (bestLabel != null && bestLabel.confidence >= 0.7f) {
                        // High confidence detection (>= 70%)
                        val labelText = bestLabel.text
                        val confidence = bestLabel.confidence

                        // Update current label if changed or confidence improved
                        if (labelText != currentLabel || confidence > currentConfidence) {
                            currentLabel = labelText
                            currentConfidence = confidence

                            val detectedInfo = DetectedObjectInfo(
                                label = labelText,
                                confidence = confidence,
                                trackingId = null // Image labeling doesn't provide tracking IDs
                            )
                            onObjectDetected(detectedInfo)

                            // Log for debugging
                            android.util.Log.d(
                                "ImageLabeling",
                                "Detected: $labelText with ${(confidence * 100).toInt()}% confidence"
                            )
                        }
                    } else if (labels.isNotEmpty()) {
                        // Medium confidence (50-70%) - still show but indicate lower confidence
                        val mediumLabel = labels.firstOrNull { it.confidence >= 0.5f }
                        if (mediumLabel != null) {
                            val labelText = mediumLabel.text
                            val confidence = mediumLabel.confidence

                            currentLabel = labelText
                            currentConfidence = confidence

                            val detectedInfo = DetectedObjectInfo(
                                label = labelText,
                                confidence = confidence,
                                trackingId = null
                            )
                            onObjectDetected(detectedInfo)

                            android.util.Log.d(
                                "ImageLabeling",
                                "Medium confidence: $labelText with ${(confidence * 100).toInt()}%"
                            )
                        }
                    } else {
                        // No confident detection, clear
                        if (currentLabel != null) {
                            currentLabel = null
                            currentConfidence = 0f
                            onObjectDetected(null)
                            android.util.Log.d("ImageLabeling", "No confident detection")
                        }
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("ImageLabeling", "Labeling failed: ${e.message}", e)
                    // Don't clear on failure, keep last known label
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    fun getCurrentLabel(): String? = currentLabel
    fun getCurrentConfidence(): Float = currentConfidence
}

// ============================================
// Detection Chip Component (with Smart Labeling)
// ============================================
@Composable
fun DetectionChip(
    label: String,
    confidence: Float
) {
    // Smart fallback for generic labels - make them sound more professional
    val displayLabel = when (label.lowercase()) {
        "food" -> "POTENTIAL RESOURCE"
        "home good", "home goods" -> "UTILITY ITEM"
        "object" -> "UNIDENTIFIED OBJECT"
        "item" -> "FIELD ITEM"
        "product" -> "SUPPLY"
        "thing" -> "UNKNOWN RESOURCE"
        else -> label.uppercase()
    }

    val displayStatus = when (label.lowercase()) {
        "food", "home good", "home goods", "object", "item", "product", "thing" ->
            "RESOURCE DETECTED"

        else ->
            "OBJECT DETECTED"
    }

    Box(
        modifier = Modifier
            .glassEffect()
            .background(
                SafetyOrange.copy(alpha = 0.3f),
                RoundedCornerShape(24.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = BioGreen,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = displayStatus,
                    color = BioGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
                Text(
                    text = displayLabel,
                    color = OffWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
            if (confidence > 0) {
                Text(
                    text = "${(confidence * 100).toInt()}%",
                    color = OffWhite.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }
    }
}

// ============================================
// Floating Search Bar with Voice Input
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingSearchBarWithVoice(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onMicClick: () -> Unit,
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .glassEffect()
            .background(
                TranslucentDarkGrey.copy(alpha = 0.8f),
                RoundedCornerShape(28.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = SafetyOrange,
                modifier = Modifier.size(24.dp)
            )

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = OffWhite,
                    fontSize = 16.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                ),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = if (isListening) "LISTENING..." else "Ask AI or point camera...",
                            color = if (isListening) BioGreen else OffWhite.copy(alpha = 0.6f),
                            fontSize = 16.sp,
                            fontFamily = if (isListening) androidx.compose.ui.text.font.FontFamily.Monospace else androidx.compose.ui.text.font.FontFamily.Default,
                            fontWeight = if (isListening) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    innerTextField()
                },
                singleLine = true,
                enabled = !isListening,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        // KEYBOARD ACTION: Trigger analysis when Enter/Done is pressed
                        if (query.isNotBlank()) {
                            onSearch()
                        }
                    }
                )
            )

            if (query.isNotEmpty()) {
                // Clear button
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = OffWhite.copy(alpha = 0.7f)
                    )
                }
                // Send button
                IconButton(
                    onClick = onSearch,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Search",
                        tint = SafetyOrange
                    )
                }
            } else {
                // Microphone button with animation
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = if (isListening)
                                BioGreen.copy(alpha = 0.3f)
                            else
                                Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable(onClick = onMicClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (isListening) {
                        // Pulsing animation while listening
                        val infiniteTransition = rememberInfiniteTransition(label = "mic")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.8f,
                            targetValue = 1.2f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "micScale"
                        )
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Listening",
                            tint = BioGreen,
                            modifier = Modifier
                                .size(24.dp)
                                .scale(scale)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice",
                            tint = OffWhite.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

// ============================================
// Targeting Reticle (Tech Overlay)
// ============================================
@Composable
fun TargetingReticle(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "reticle")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reticleAlpha"
    )

    Box(modifier = modifier) {
        val bracketSize = 40.dp
        val strokeWidth = 3.dp
        val reticleColor = Color(0xFF00FF00) // Bright green for tech feel

        // Top-Left Bracket
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .background(reticleColor.copy(alpha = alpha))
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .background(reticleColor.copy(alpha = alpha))
            )
        }

        // Top-Right Bracket
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .align(Alignment.TopEnd)
                    .background(reticleColor.copy(alpha = alpha))
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .align(Alignment.TopEnd)
                    .background(reticleColor.copy(alpha = alpha))
            )
        }

        // Bottom-Left Bracket
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .align(Alignment.BottomStart)
                    .background(reticleColor.copy(alpha = alpha))
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .align(Alignment.BottomStart)
                    .background(reticleColor.copy(alpha = alpha))
            )
        }

        // Bottom-Right Bracket
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .align(Alignment.BottomEnd)
                    .background(reticleColor.copy(alpha = alpha))
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .align(Alignment.BottomEnd)
                    .background(reticleColor.copy(alpha = alpha))
            )
        }

        // Center crosshair
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(20.dp)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.dp)
                    .align(Alignment.Center)
                    .background(reticleColor.copy(alpha = alpha * 0.5f))
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(20.dp)
                    .align(Alignment.Center)
                    .background(reticleColor.copy(alpha = alpha * 0.5f))
            )
        }
    }
}

// ============================================
// HUD Overlay - Complete Heads-Up Display
// ============================================
@Composable
fun HUDOverlay(
    modifier: Modifier = Modifier,
    detectedObject: DetectedObjectInfo?,
    isAnalyzing: Boolean,
    analysisResult: SpeciesAnalysis?
) {
    // Determine HUD color based on safety level
    val hudColor = when {
        analysisResult != null -> when (analysisResult.safetyLevel) {
            SafetyLevel.EDIBLE -> Color(0xFF00FF00) // Green - Safe
            SafetyLevel.TOXIC -> Color(0xFFFF0000) // Red - Dangerous
            SafetyLevel.CAUTION -> Color(0xFFFFFF00) // Yellow - Caution
            SafetyLevel.UNKNOWN -> Color(0xFF00FF00) // Green - Default
        }

        detectedObject != null -> Color(0xFF00FF00) // Green when detecting
        else -> Color(0xFF00FF00) // Green default
    }

    val statusText = when {
        analysisResult != null -> when (analysisResult.safetyLevel) {
            SafetyLevel.EDIBLE -> "SAFE - EDIBLE"
            SafetyLevel.TOXIC -> "DANGER - TOXIC"
            SafetyLevel.CAUTION -> "CAUTION"
            SafetyLevel.UNKNOWN -> "ANALYSIS COMPLETE"
        }

        isAnalyzing -> "ANALYZING..."
        detectedObject != null -> "TARGET LOCKED"
        else -> "SCANNING..."
    }

    val confidence = detectedObject?.confidence ?: 0f

    Box(modifier = modifier) {
        // Center HUD Frame
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.Center)
        ) {
            HUDFrame(color = hudColor)
        }

        // Scanning Status Text at Bottom (Blinking)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 320.dp)
        ) {
            BlinkingScanningText(
                text = statusText,
                confidence = if (detectedObject != null) confidence else null,
                color = hudColor
            )
        }
    }
}

// ============================================
// HUD Frame - Green Square Corners
// ============================================
@Composable
fun HUDFrame(
    color: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hudFrame")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "frameAlpha"
    )

    Box(modifier = modifier) {
        val bracketSize = 50.dp
        val strokeWidth = 4.dp
        val animatedColor = color.copy(alpha = alpha)

        // Top-Left Corner
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .background(animatedColor)
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .background(animatedColor)
            )
        }

        // Top-Right Corner
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .align(Alignment.TopEnd)
                    .background(animatedColor)
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .align(Alignment.TopEnd)
                    .background(animatedColor)
            )
        }

        // Bottom-Left Corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .align(Alignment.BottomStart)
                    .background(animatedColor)
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .align(Alignment.BottomStart)
                    .background(animatedColor)
            )
        }

        // Bottom-Right Corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(bracketSize)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(bracketSize)
                    .height(strokeWidth)
                    .align(Alignment.BottomEnd)
                    .background(animatedColor)
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .height(bracketSize)
                    .align(Alignment.BottomEnd)
                    .background(animatedColor)
            )
        }

        // Center crosshair
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(24.dp)
        ) {
            // Horizontal line
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(2.dp)
                    .align(Alignment.Center)
                    .background(animatedColor.copy(alpha = alpha * 0.6f))
            )
            // Vertical line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(24.dp)
                    .align(Alignment.Center)
                    .background(animatedColor.copy(alpha = alpha * 0.6f))
            )
        }
    }
}

// ============================================
// Blinking Scanning Text
// ============================================
@Composable
fun BlinkingScanningText(
    text: String,
    confidence: Float?,
    color: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanning")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanningAlpha"
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color.Black.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            color.copy(alpha = alpha)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Blinking indicator dot
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(color.copy(alpha = alpha), CircleShape)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = text,
                    color = color.copy(alpha = alpha),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )

                if (confidence != null) {
                    Text(
                        text = "[${(confidence * 100).toInt()}%]",
                        color = color.copy(alpha = alpha * 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// ============================================
// Confidence Indicator (Blinking Tech Display) - OLD VERSION
// ============================================
@Composable
fun ConfidenceIndicator(confidence: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "confidence")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "confidenceAlpha"
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF00FF00).copy(alpha = 0.2f)
        ),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color(0xFF00FF00).copy(alpha = alpha)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Scanning indicator
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(Color(0xFF00FF00).copy(alpha = alpha), CircleShape)
            )

            Text(
                text = "CONFIDENCE: ${(confidence * 100).toInt()}%",
                color = Color(0xFF00FF00).copy(alpha = alpha),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
    }
}

// ============================================
// Focus Frame (Center Guide)
// ============================================
@Composable
fun FocusFrame(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "focus")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "focusAlpha"
    )

    Box(
        modifier = modifier
            .background(Color.Transparent)
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Corner indicators
        val cornerSize = 32.dp
        val strokeWidth = 4.dp

        // Top-left corner
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(cornerSize)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(strokeWidth)
                    .background(Color.White.copy(alpha = alpha))
            )
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = alpha))
            )
        }

        // Top-right corner
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(cornerSize)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(strokeWidth)
                    .background(Color.White.copy(alpha = alpha))
            )
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .fillMaxHeight()
                    .align(Alignment.TopEnd)
                    .background(Color.White.copy(alpha = alpha))
            )
        }

        // Bottom-left corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(cornerSize)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(strokeWidth)
                    .align(Alignment.BottomStart)
                    .background(Color.White.copy(alpha = alpha))
            )
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = alpha))
            )
        }

        // Bottom-right corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(cornerSize)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(strokeWidth)
                    .align(Alignment.BottomEnd)
                    .background(Color.White.copy(alpha = alpha))
            )
            Box(
                modifier = Modifier
                    .width(strokeWidth)
                    .fillMaxHeight()
                    .align(Alignment.TopEnd)
                    .background(Color.White.copy(alpha = alpha))
            )
        }
    }
}

// ============================================
// Results Bottom Sheet with Chat Interface
// ============================================
@Composable
fun ResultsBottomSheet(
    detectedObject: DetectedObjectInfo?,
    chatHistory: List<ScannerChatMessage>,
    isAnalyzing: Boolean,
    onDismiss: () -> Unit,
    onRefine: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.7f)
            .glassEffect()
            .background(
                TranslucentDarkGrey.copy(alpha = 0.95f),
                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // Header with handle bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                // Handle bar
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        .align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI CHAT",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = SafetyOrange
                        )
                        if (chatHistory.isNotEmpty()) {
                            Text(
                                text = "${chatHistory.size} messages",
                                fontSize = 13.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = OffWhite.copy(alpha = 0.7f)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = OffWhite
                        )
                    }
                }
            }

            HorizontalDivider()

            // Chat messages area (scrollable)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                reverseLayout = true // New messages appear at bottom
            ) {
                // Show chat messages in reverse order (newest at bottom)
                items(chatHistory.reversed()) { message ->
                    ScannerChatBubble(message = message)
                }

                // Loading indicator (appears at bottom while analyzing)
                if (isAnalyzing) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 16.dp,
                                    bottomStart = 16.dp,
                                    bottomEnd = 16.dp
                                ),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 3.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "AI is thinking...",
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Empty state when no messages
                if (chatHistory.isEmpty() && !isAnalyzing) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "AI",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(64.dp)
                                )
                                Text(
                                    text = "Ready to analyze",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Point camera at an object or type a question",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// OLD SCANNER SCREEN - Data Classes
// ============================================
data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

enum class RiskLevel {
    SAFE, CAUTION, DANGER, UNKNOWN
}

// ============================================
// SCANNER SCREEN (Central/Prominent Tab)
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(onStartListening: ((String) -> Unit) -> Unit) {
    var textInput by remember { mutableStateOf("") }
    var chatMessages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var isListening by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var currentRiskLevel by remember { mutableStateOf(RiskLevel.UNKNOWN) }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Pulsing animation for the button
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val pulseShadow by animateDpAsState(
        targetValue = if (isListening) 24.dp else 12.dp,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "pulseShadow"
    )

    // Dynamic button color based on risk level
    val buttonColor = when (currentRiskLevel) {
        RiskLevel.SAFE -> Color(0xFF4CAF50) // Green
        RiskLevel.CAUTION -> Color(0xFFFFC107) // Yellow
        RiskLevel.DANGER -> Color(0xFFF44336) // Red
        RiskLevel.UNKNOWN -> MaterialTheme.colorScheme.primary
    }

    val animatedButtonColor by animateColorAsState(
        targetValue = buttonColor,
        animationSpec = tween(500)
    )

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = "AI Scanner",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.weight(0.3f))

                // Status Text
                AnimatedVisibility(
                    visible = isListening,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "🎤 Listening...",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Massive Pulsing Circular Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(200.dp)
                        .scale(if (isListening) pulseScale else 1f)
                        .shadow(
                            elevation = if (isListening) pulseShadow else 12.dp,
                            shape = CircleShape,
                            ambientColor = animatedButtonColor,
                            spotColor = animatedButtonColor
                        )
                        .clip(CircleShape)
                        .background(animatedButtonColor)
                        .clickable(enabled = !isLoading) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!isListening) {
                                isListening = true
                                onStartListening { spokenText ->
                                    isListening = false
                                    if (spokenText.isNotBlank()) {
                                        processInput(
                                            spokenText,
                                            chatMessages = chatMessages,
                                            onMessagesUpdate = { chatMessages = it },
                                            onRiskLevelUpdate = { currentRiskLevel = it },
                                            onLoadingUpdate = { isLoading = it },
                                            coroutineScope = coroutineScope
                                        )
                                    }
                                }
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (isLoading) Icons.Default.HourglassEmpty else Icons.Default.Mic,
                        contentDescription = "Voice Input",
                        tint = Color.White,
                        modifier = Modifier.size(80.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = when {
                        isLoading -> "AI is analyzing..."
                        isListening -> "Speak now"
                        else -> "Tap to analyze"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when (currentRiskLevel) {
                        RiskLevel.SAFE -> "✓ Safe"
                        RiskLevel.CAUTION -> "⚠ Caution"
                        RiskLevel.DANGER -> "⚠ Danger"
                        RiskLevel.UNKNOWN -> "Status: Ready"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = buttonColor
                )

                Spacer(modifier = Modifier.weight(0.3f))

                // Modern Text Input Field
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            "Or type your question here...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (textInput.isNotBlank()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    processInput(
                                        textInput,
                                        chatMessages = chatMessages,
                                        onMessagesUpdate = { chatMessages = it },
                                        onRiskLevelUpdate = { currentRiskLevel = it },
                                        onLoadingUpdate = { isLoading = it },
                                        coroutineScope = coroutineScope
                                    )
                                    textInput = ""
                                }
                            },
                            enabled = textInput.isNotBlank() && !isLoading
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Send",
                                tint = if (textInput.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Chat Bubbles - Slides up from bottom
            AnimatedVisibility(
                visible = chatMessages.isNotEmpty(),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Card(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Analysis Results",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(onClick = { chatMessages = emptyList() }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            reverseLayout = true
                        ) {
                            items(chatMessages.reversed()) { message ->
                                ChatBubble(message)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// Scanner Chat Bubble Component (for ResultsBottomSheet)
// ============================================
@Composable
fun ScannerChatBubble(message: ScannerChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .glassEffect()
                .background(
                    if (message.isUser)
                        SafetyOrange.copy(alpha = 0.3f)
                    else
                        TranslucentDarkGrey.copy(alpha = 0.6f),
                    RoundedCornerShape(
                        topStart = if (message.isUser) 16.dp else 4.dp,
                        topEnd = if (message.isUser) 4.dp else 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = 16.dp
                    )
                )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!message.isUser) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "AI",
                            tint = BioGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AI ASSISTANT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = BioGreen
                        )
                    }
                }

                Text(
                    text = message.text,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = OffWhite
                )
            }
        }
    }
}

// ============================================
// Chat Bubble Component (for old Scanner)
// ============================================
@Composable
fun ChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isUser) 16.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!message.isUser) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "AI",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AI Assistant",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Text(
                    text = message.text,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    color = if (message.isUser)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else
                        MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// ============================================
// Input Processing Logic
// ============================================
private fun processInput(
    input: String,
    chatMessages: List<ChatMessage>,
    onMessagesUpdate: (List<ChatMessage>) -> Unit,
    onRiskLevelUpdate: (RiskLevel) -> Unit,
    onLoadingUpdate: (Boolean) -> Unit,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    // Add user message
    onMessagesUpdate(chatMessages + ChatMessage(input, isUser = true))
    onLoadingUpdate(true)

    coroutineScope.launch {
        try {
            // Use SurvivalBrain for analysis
            val survivalBrain = SurvivalBrain()

            val response = survivalBrain.analyzeTarget(
                label = input,
                userQuestion = "Include a risk assessment. Provide practical survival advice."
            )

            // Check if system is offline
            if (response.startsWith("System Offline")) {
                val errorMessage =
                    "AI Model not initialized. Please restart the app or check model loading."
                onMessagesUpdate(
                    chatMessages + ChatMessage(input, isUser = true) + ChatMessage(
                        errorMessage,
                        isUser = false
                    )
                )
                onRiskLevelUpdate(RiskLevel.UNKNOWN)
                onLoadingUpdate(false)
                return@launch
            }

            // Parse risk level from response
            val riskLevel = when {
                response.contains("SAFE", ignoreCase = true) ||
                        response.contains("safe to", ignoreCase = true) ||
                        response.contains("edible", ignoreCase = true) -> RiskLevel.SAFE

                response.contains("DANGER", ignoreCase = true) ||
                        response.contains("dangerous", ignoreCase = true) ||
                        response.contains("poisonous", ignoreCase = true) ||
                        response.contains("toxic", ignoreCase = true) -> RiskLevel.DANGER

                response.contains("CAUTION", ignoreCase = true) ||
                        response.contains("caution", ignoreCase = true) ||
                        response.contains("careful", ignoreCase = true) -> RiskLevel.CAUTION

                else -> RiskLevel.UNKNOWN
            }

            onRiskLevelUpdate(riskLevel)
            onMessagesUpdate(
                chatMessages + ChatMessage(
                    input,
                    isUser = true
                ) + ChatMessage(response, isUser = false)
            )

        } catch (e: Exception) {
            val errorMessage =
                "I apologize, but I encountered an error processing your request. Please ensure the AI model is loaded."
            onMessagesUpdate(
                chatMessages + ChatMessage(input, isUser = true) + ChatMessage(
                    errorMessage,
                    isUser = false
                )
            )
            onRiskLevelUpdate(RiskLevel.UNKNOWN)
        } finally {
            onLoadingUpdate(false)
        }
    }
}

// ============================================
// WIKI VIEWMODEL
// ============================================
class WikiViewModel(application: Application) : AndroidViewModel(application) {
    private val _wikiItems = MutableStateFlow<List<WikiItem>>(emptyList())
    val wikiItems: StateFlow<List<WikiItem>> = _wikiItems

    init {
        // Load all items from WikiRepository and shuffle for freshness
        _wikiItems.value = WikiRepository.allItems.shuffled()
        android.util.Log.d(
            "WikiViewModel",
            "Loaded ${_wikiItems.value.size} wiki items (shuffled)"
        )
    }

    fun refreshItems() {
        // Re-shuffle items for fresh experience
        _wikiItems.value = WikiRepository.allItems.shuffled()
    }
}

// ============================================
// WIKI SCREEN (Inshorts Style with Vertical Pager)
// ============================================
@OptIn(
    ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)
@Composable
fun WikiScreen() {
    // Use ViewModel with shuffled items for fresh experience
    val viewModel: WikiViewModel = viewModel()
    val wikiItems by viewModel.wikiItems.collectAsState()
    val haptic = LocalHapticFeedback.current

    // Only show pager when items are loaded
    if (wikiItems.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val pagerState =
        androidx.compose.foundation.pager.rememberPagerState(pageCount = { wikiItems.size })

    Box(modifier = Modifier.fillMaxSize()) {
        // Vertical Pager for swipeable cards with parallax
        androidx.compose.foundation.pager.VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            // Calculate page offset for parallax effect
            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

            InshortsStyleCard(
                item = wikiItems[page],
                onReadSource = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                pageOffset = pageOffset
            )
        }

        // Page indicator (shows current position out of total)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Current page number
                    Text(
                        text = "${pagerState.currentPage + 1}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    // Divider line
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .background(Color.White.copy(alpha = 0.5f))
                    )

                    // Total pages
                    Text(
                        text = "${wikiItems.size}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // Shuffle button at top right
        FloatingActionButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.refreshItems()
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(48.dp),
            containerColor = Color.Black.copy(alpha = 0.6f),
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 4.dp,
                pressedElevation = 8.dp
            )
        ) {
            Icon(
                imageVector = Icons.Default.Shuffle,
                contentDescription = "Shuffle items",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ============================================
// Get Pastel Color Based on Category
// ============================================
fun getPastelColorForCategory(category: String): Color {
    return when {
        category.contains("Edible", ignoreCase = true) ||
                category.contains("Plant", ignoreCase = true) ->
            Color(0xFFB8E6B8) // Pastel green

        category.contains("Medicinal", ignoreCase = true) ||
                category.contains("First Aid", ignoreCase = true) ||
                category.contains("Wound", ignoreCase = true) ||
                category.contains("Pain", ignoreCase = true) ->
            Color(0xFFD4B8E6) // Pastel purple

        category.contains("Fire", ignoreCase = true) ->
            Color(0xFFFFD4B8) // Pastel orange

        category.contains("Water", ignoreCase = true) ||
                category.contains("Hydration", ignoreCase = true) ->
            Color(0xFFB8D4FF) // Pastel blue

        category.contains("Shelter", ignoreCase = true) ||
                category.contains("Material", ignoreCase = true) ->
            Color(0xFFD4C4B8) // Pastel brown

        category.contains("Navigation", ignoreCase = true) ||
                category.contains("Tool", ignoreCase = true) ->
            Color(0xFFB8D4D4) // Pastel teal

        category.contains("Food", ignoreCase = true) ||
                category.contains("Fruit", ignoreCase = true) ->
            Color(0xFFFFE6B8) // Pastel yellow

        category.contains("Foraging", ignoreCase = true) ||
                category.contains("Safety", ignoreCase = true) ->
            Color(0xFFFFB8D4) // Pastel pink

        else -> Color(0xFFE6E6E6) // Pastel gray (default)
    }
}

// ============================================
// INSHORTS STYLE CARD (Full Screen Swipeable with Parallax)
// ============================================
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class
)
@Composable
fun InshortsStyleCard(
    item: WikiItem,
    onReadSource: () -> Unit,
    pageOffset: Float = 0f
) {
    var showChatBottomSheet by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Get pastel background color based on category
    val pastelBackgroundColor = remember(item.category) {
        getPastelColorForCategory(item.category)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Top Half: Visual with large icon (with parallax effect)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .background(pastelBackgroundColor) // Use pastel color
                .align(Alignment.TopCenter),
            contentAlignment = Alignment.Center
        ) {
            // Massive Icon with Parallax Animation
            Icon(
                imageVector = item.icon,
                contentDescription = item.title,
                tint = item.color.copy(alpha = 0.4f), // Use category color with low opacity
                modifier = Modifier
                    .size(180.dp)
                    .graphicsLayer {
                        // Parallax effect: icon moves slower (0.3x speed) than page
                        translationY = pageOffset * 300f * 0.3f
                        alpha = 1f - (kotlin.math.abs(pageOffset) * 0.5f).coerceIn(0f, 1f)
                    }
            )

            // Subtle gradient overlay for better readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                pastelBackgroundColor.copy(alpha = 0.5f)
                            ),
                            startY = 0f,
                            endY = Float.POSITIVE_INFINITY
                        )
                    )
            )

            // Category badge at top
            Card(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = item.category.uppercase(),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        // Bottom Half: Content card overlaying the visual with background blur effect
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.55f)
                .align(Alignment.BottomCenter)
        ) {
            // Gradient overlay for better readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                pastelBackgroundColor.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                MaterialTheme.colorScheme.surface
                            ),
                            startY = 0f,
                            endY = 400f
                        )
                    )
            )

            Card(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top section: Headline and summary
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Headline (Bold, Large)
                    Text(
                        text = item.title,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 36.sp
                    )

                    HorizontalDivider(
                        thickness = 3.dp,
                        color = item.color,
                        modifier = Modifier.width(60.dp)
                    )

                    // The "Short" - 60-word summary
                    Text(
                        text = item.summary,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Bottom section: Read Source button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            onReadSource()
                            showChatBottomSheet = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = item.color
                        ),
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 8.dp
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "DEEP DIVE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        } // End of new Box wrapper for gradient
    }

    // Wiki Chat Bottom Sheet (Modal Popup)
    if (showChatBottomSheet) {
        WikiChatBottomSheet(
            item = item,
            onDismiss = { showChatBottomSheet = false }
        )
    }
}

// ============================================
// Wiki Chat Bottom Sheet (Modal with AI Chat Interface)
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WikiChatBottomSheet(
    item: WikiItem,
    onDismiss: () -> Unit
) {
    var userInput by remember { mutableStateOf("") }
    var chatMessages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Add initial AI greeting when opened
    LaunchedEffect(Unit) {
        val greeting =
            "Hello! I'm your survival AI assistant for ${item.title}. Ask me anything about ${item.category.lowercase()} techniques, safety precautions, or practical applications."
        chatMessages = listOf(ChatMessage(greeting, isUser = false))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onDismiss)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .align(Alignment.BottomCenter)
                .clickable(enabled = false) {}, // Prevent click-through
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(item.color.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.color,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Text(
                                text = item.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "AI Chat • ${item.category}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                // Chat Messages Area
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    reverseLayout = true // New messages appear at bottom
                ) {
                    items(chatMessages.reversed()) { message ->
                        ChatBubble(message)
                    }

                    // Loading indicator
                    if (isLoading) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    shape = RoundedCornerShape(
                                        topStart = 4.dp,
                                        topEnd = 16.dp,
                                        bottomStart = 16.dp,
                                        bottomEnd = 16.dp
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 3.dp,
                                            color = item.color
                                        )
                                        Text(
                                            text = "AI is thinking...",
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Input Area at Bottom
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = userInput,
                        onValueChange = { userInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text("Ask about ${item.title}...")
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = item.color,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (userInput.isNotBlank() && !isLoading) {
                                    val question = userInput
                                    chatMessages =
                                        chatMessages + ChatMessage(question, isUser = true)
                                    userInput = ""
                                    isLoading = true

                                    coroutineScope.launch {
                                        try {
                                            val survivalBrain = SurvivalBrain()
                                            val response = survivalBrain.analyzeTarget(
                                                label = item.title,
                                                userQuestion = question
                                            )
                                            chatMessages =
                                                chatMessages + ChatMessage(response, isUser = false)
                                        } catch (e: Exception) {
                                            chatMessages = chatMessages + ChatMessage(
                                                "Error: ${e.message ?: "Unable to process request"}",
                                                isUser = false
                                            )
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                }
                            }
                        )
                    )

                    // Send Button
                    FloatingActionButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (userInput.isNotBlank() && !isLoading) {
                                val question = userInput
                                chatMessages = chatMessages + ChatMessage(question, isUser = true)
                                userInput = ""
                                isLoading = true

                                coroutineScope.launch {
                                    try {
                                        val survivalBrain = SurvivalBrain()
                                        val response = survivalBrain.analyzeTarget(
                                            label = item.title,
                                            userQuestion = question
                                        )
                                        chatMessages =
                                            chatMessages + ChatMessage(response, isUser = false)
                                    } catch (e: Exception) {
                                        chatMessages = chatMessages + ChatMessage(
                                            "Error: ${e.message ?: "Unable to process request"}",
                                            isUser = false
                                        )
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        },
                        containerColor = item.color,
                        contentColor = Color.White,
                        modifier = Modifier.size(56.dp),
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 8.dp
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

// ============================================
// Generate Detailed Wiki Guide using AI
// ============================================
suspend fun generateDetailedWikiGuide(item: WikiItem): String {
    return withContext(Dispatchers.IO) {
        try {
            val survivalBrain = SurvivalBrain()

            // User-requested prompt format
            val context = MyApplication.instance.applicationContext
            val response = survivalBrain.analyzeTarget(
                label = item.title,
                userQuestion = "Give me a detailed, step-by-step survival guide for: ${item.title}."
            )

            if (response.startsWith("System Offline")) {
                return@withContext """Detailed Guide: ${item.title}
                
System Status: AI currently offline

Quick Summary:
${item.summary}

For full details, please ensure the AI model is loaded and try again."""
            }

            response
        } catch (e: Exception) {
            """Error Loading Guide: ${item.title}

${item.summary}

Technical Error: ${e.message ?: "Unknown error occurred"}"""
        }
    }
}

// ============================================
// OLD WIKI CARD (kept for reference, can be deleted)
// ============================================
@Composable
fun WikiCard(item: WikiItem) {
    var isExpanded by remember { mutableStateOf(false) }
    var aiSummary by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Smooth animation for card expansion
    val animatedHeight by animateDpAsState(
        targetValue = if (isExpanded) 280.dp else 140.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row with Icon and Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Icon Circle
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(item.color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = item.color,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Title and Category
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.category,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Expandable Content Area
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )

                    if (isLoading) {
                        // Loading state
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 3.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "AI is generating summary...",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    } else if (aiSummary != null) {
                        // AI Summary Content
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "AI Generated",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "AI Summary",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = aiSummary!!,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Read More Button
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isExpanded = !isExpanded

                    // Generate AI summary when expanding for the first time
                    if (isExpanded && aiSummary == null && !isLoading) {
                        isLoading = true
                        coroutineScope.launch {
                            aiSummary = generateAISummary(item)
                            isLoading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isExpanded)
                        MaterialTheme.colorScheme.surfaceVariant
                    else
                        MaterialTheme.colorScheme.primary,
                    contentColor = if (isExpanded)
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else
                        MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 6.dp
                )
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Show Less" else "Read More",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isExpanded) "Show Less" else "Read More",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

// ============================================
// Safety Badge Component
// ============================================
@Composable
fun SafetyBadge(safetyLevel: SafetyLevel, isEdible: Boolean) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = safetyLevel.color
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when (safetyLevel) {
                    SafetyLevel.EDIBLE -> Icons.Default.CheckCircle
                    SafetyLevel.TOXIC -> Icons.Default.Dangerous
                    SafetyLevel.CAUTION -> Icons.Default.Warning
                    SafetyLevel.UNKNOWN -> Icons.Default.Help
                },
                contentDescription = safetyLevel.displayName,
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Safety Assessment",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = safetyLevel.displayName,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ============================================
// Info Card Component
// ============================================
@Composable
fun InfoCard(
    title: String,
    icon: ImageVector,
    iconColor: Color,
    content: String,
    backgroundColor: Color = Color.Transparent
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (backgroundColor != Color.Transparent)
                backgroundColor
            else
                MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = content,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
            )
        }
    }
}

// ============================================
// Refine Details Dialog
// ============================================
@Composable
fun RefineDetailsDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var visualDetails by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Refine",
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Add Visual Details",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Describe what you see to improve accuracy:",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = visualDetails,
                    onValueChange = { visualDetails = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text("e.g., Purple flowers, hairy stem, oval leaves")
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                // Helpful hints
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "💡 Helpful details:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• Flower/leaf color and shape",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Stem texture (smooth, hairy, thorny)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Size and growth pattern",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Fruit or berry characteristics",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (visualDetails.isNotBlank()) {
                        onConfirm(visualDetails)
                    }
                },
                enabled = visualDetails.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Refine Analysis")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

// ============================================
// TOOLS DIALOGS
// ============================================

@Composable
fun FlashlightDialog(
    hardwareManager: HardwareManager,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    onDismiss: () -> Unit
) {
    // Observe flashlight state from HardwareManager
    val isFlashlightOn by hardwareManager.isFlashlightOn.collectAsState()
    var isSOSActive by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            hardwareManager.turnOffFlashlight()
            hardwareManager.stopSOS()
            onDismiss()
        },
        title = {
            Text("Flashlight & SOS", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Flashlight Toggle
                Button(
                    onClick = {
                        if (isFlashlightOn) {
                            // Turn OFF
                            hardwareManager.setFlashlight(false, coroutineScope)
                        } else {
                            // Turn ON and stop SOS if active
                            if (isSOSActive) {
                                hardwareManager.stopSOS()
                                isSOSActive = false
                            }
                            hardwareManager.setFlashlight(true, coroutineScope)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFlashlightOn) Color(0xFFFFA726) else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = if (isFlashlightOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isFlashlightOn) "Turn OFF" else "Turn ON")
                }

                // SOS Toggle
                Button(
                    onClick = {
                        if (isSOSActive) {
                            hardwareManager.stopSOS()
                            isSOSActive = false
                        } else {
                            // Turn off flashlight if on
                            if (isFlashlightOn) {
                                hardwareManager.setFlashlight(false, coroutineScope)
                            }
                            hardwareManager.signalSOS(coroutineScope)
                            isSOSActive = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSOSActive) Color(0xFFEF5350) else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSOSActive) "Stop SOS" else "Start SOS Signal")
                }

                if (isSOSActive) {
                    Text(
                        text = "SOS Pattern: ... --- ... (repeating)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                hardwareManager.turnOffFlashlight()
                hardwareManager.stopSOS()
                onDismiss()
            }) {
                Text("Close")
            }
        }
    )
}

@Composable
fun CompassDialog(
    hardwareManager: HardwareManager,
    onDismiss: () -> Unit
) {
    val azimuth by hardwareManager.azimuth.collectAsState()
    val direction = hardwareManager.getCompassDirection(azimuth)

    LaunchedEffect(Unit) {
        hardwareManager.startCompass()
    }

    AlertDialog(
        onDismissRequest = {
            hardwareManager.stopCompass()
            onDismiss()
        },
        title = {
            Text("Compass", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Compass Visual
                Box(
                    modifier = Modifier.size(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Compass circle
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                CircleShape
                            )
                    )

                    // Needle pointing to magnetic north
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = "Compass Needle",
                        tint = Color.Red,
                        modifier = Modifier
                            .size(100.dp)
                            .graphicsLayer {
                                rotationZ = azimuth
                            }
                    )
                }

                // Direction Text
                Text(
                    text = direction,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Azimuth Value
                Text(
                    text = "${azimuth.toInt()}°",
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                hardwareManager.stopCompass()
                onDismiss()
            }) {
                Text("Close")
            }
        }
    )
}

@Composable
fun GPSDialog(
    hardwareManager: HardwareManager,
    onDismiss: () -> Unit
) {
    val locationString by hardwareManager.locationString.collectAsState()
    var hasPermission by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val result = hardwareManager.getCurrentLocation()
        hasPermission = !result.contains("permission")
    }

    AlertDialog(
        onDismissRequest = {
            hardwareManager.stopLocationUpdates()
            onDismiss()
        },
        title = {
            Text("GPS Coordinates", fontWeight = FontWeight.Bold)
        },
        text = {
            if (!hasPermission) {
                Text("Location permission is required")
            } else if (locationString == null || locationString!!.contains("Acquiring")) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(locationString ?: "Acquiring GPS signal...")
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = locationString!!,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                hardwareManager.stopLocationUpdates()
                onDismiss()
            }) {
                Text("Close")
            }
        }
    )
}



// ============================================
// WATER FINDER SCREEN (Slope Detector)
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterFinderScreen() {
    val context = LocalContext.current
    val sensorManager =
        remember { context.getSystemService(android.content.Context.SENSOR_SERVICE) as android.hardware.SensorManager }
    val haptic = LocalHapticFeedback.current

    // Sensor values
    var pitch by remember { mutableStateOf(0f) }
    var roll by remember { mutableStateOf(0f) }
    var isAligned by remember { mutableStateOf(false) }

    // Calculate bubble position (-1 to 1 range)
    val bubbleX = remember(roll) { (roll / 45f).coerceIn(-1f, 1f) }
    val bubbleY = remember(pitch) { (pitch / 45f).coerceIn(-1f, 1f) }

    // Calculate slope magnitude (0 to 1)
    val slopeMagnitude = remember(pitch, roll) {
        kotlin.math.sqrt((pitch * pitch + roll * roll).toDouble()).toFloat() / 45f
    }

    // Aligned when pointing mostly downward (steep slope)
    val wasAligned = remember { mutableStateOf(false) }
    LaunchedEffect(pitch, roll) {
        val magnitude = kotlin.math.sqrt((pitch * pitch + roll * roll).toDouble()).toFloat()
        isAligned = magnitude > 20f && pitch > 10f // Tilted forward and steep

        // Vibrate when becoming aligned
        if (isAligned && !wasAligned.value) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned.value = isAligned
    }

    // Sensor listener
    DisposableEffect(Unit) {
        val gravitySensor = sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)

        val listener = object : android.hardware.SensorEventListener {
            override fun onSensorChanged(event: android.hardware.SensorEvent?) {
                event?.let {
                    val x = it.values[0]
                    val y = it.values[1]
                    val z = it.values[2]

                    // Calculate pitch (rotation around X-axis)
                    pitch = Math.toDegrees(
                        kotlin.math.atan2(
                            y.toDouble(),
                            kotlin.math.sqrt((x * x + z * z).toDouble())
                        )
                    ).toFloat()

                    // Calculate roll (rotation around Y-axis)
                    roll = Math.toDegrees(
                        kotlin.math.atan2(
                            x.toDouble(),
                            kotlin.math.sqrt((y * y + z * z).toDouble())
                        )
                    ).toFloat()
                }
            }

            override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(
            listener,
            gravitySensor,
            android.hardware.SensorManager.SENSOR_DELAY_UI
        )

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = SafetyOrange
                        )
                        Text(
                            text = "WATER FINDER",
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = OffWhite
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepCharcoal,
                    titleContentColor = OffWhite
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(DeepCharcoal),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Info Card
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassEffect()
                            .background(
                                BioGreen.copy(alpha = 0.15f),
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = BioGreen,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SLOPE DETECTOR",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = BioGreen
                                )
                                Text(
                                    text = "Water flows downhill. Follow the gravity vector to find valleys.",
                                    fontSize = 13.sp,
                                    color = OffWhite.copy(alpha = 0.8f),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    // Status indicator
                    if (isAligned) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassEffect()
                                .background(
                                    BioGreen.copy(alpha = 0.2f),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = BioGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "ALIGNED - STEEPEST DOWNHILL PATH",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = BioGreen
                                )
                            }
                        }
                    }
                }

                // Center: Bubble Level Visualization
                Box(
                    modifier = Modifier
                        .size(320.dp)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Outer target circle
                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .border(
                                width = 4.dp,
                                color = if (isAligned) BioGreen else SafetyOrange.copy(alpha = 0.5f),
                                shape = CircleShape
                            )
                    )

                    // Middle circle
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .border(
                                width = 2.dp,
                                color = if (isAligned) BioGreen.copy(alpha = 0.6f) else SafetyOrange.copy(
                                    alpha = 0.3f
                                ),
                                shape = CircleShape
                            )
                    )

                    // Inner circle
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .border(
                                width = 2.dp,
                                color = if (isAligned) BioGreen.copy(alpha = 0.4f) else SafetyOrange.copy(
                                    alpha = 0.2f
                                ),
                                shape = CircleShape
                            )
                    )

                    // Center crosshair
                    Box(
                        modifier = Modifier.size(40.dp)
                    ) {
                        // Horizontal line
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(2.dp)
                                .align(Alignment.Center)
                                .background(if (isAligned) BioGreen else OffWhite.copy(alpha = 0.5f))
                        )
                        // Vertical line
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(40.dp)
                                .align(Alignment.Center)
                                .background(if (isAligned) BioGreen else OffWhite.copy(alpha = 0.5f))
                        )
                    }

                    // Moving bubble (represents phone tilt)
                    val maxOffset = 120.dp
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .offset(
                                x = (bubbleX * maxOffset.value).dp,
                                y = (bubbleY * maxOffset.value).dp
                            )
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                ambientColor = if (isAligned) BioGreen else SafetyOrange,
                                spotColor = if (isAligned) BioGreen else SafetyOrange
                            )
                            .background(
                                if (isAligned) BioGreen else SafetyOrange,
                                CircleShape
                            )
                            .border(
                                width = 3.dp,
                                color = Color.White.copy(alpha = 0.5f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = "Water droplet",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Bottom: Readings and Instructions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Slope magnitude bar
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SLOPE MAGNITUDE",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = OffWhite.copy(alpha = 0.7f)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(24.dp)
                                .glassEffect()
                                .background(
                                    TranslucentDarkGrey.copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(slopeMagnitude.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            colors = listOf(
                                                BioGreen,
                                                SafetyOrange
                                            )
                                        ),
                                        RoundedCornerShape(12.dp)
                                    )
                            )
                        }

                        Text(
                            text = "${(slopeMagnitude * 100).toInt()}% INCLINE",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = if (slopeMagnitude > 0.5f) SafetyOrange else BioGreen
                        )
                    }

                    // Sensor readings
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassEffect()
                            .background(
                                TranslucentDarkGrey.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "PITCH",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = OffWhite.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = "${pitch.toInt()}°",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = OffWhite
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(50.dp)
                                    .background(OffWhite.copy(alpha = 0.2f))
                            )

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "ROLL",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = OffWhite.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = "${roll.toInt()}°",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = OffWhite
                                )
                            }
                        }
                    }

                    // Instructions
                    Text(
                        text = "Hold phone flat and tilt to find downhill direction",
                        fontSize = 13.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = OffWhite.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// ============================================
// SURVIVAL TRAINER SCREEN (Quiz Mode)
// ============================================

// Quiz Question Data Class
data class QuizQuestion(
    val scenario: String,
    val correctAnswer: String,
    val options: List<String>,
    val explanation: String,
    val wikiItem: WikiItem
)

// Generate quiz questions from WikiRepository
fun generateQuizQuestions(): List<QuizQuestion> {
    val questions = mutableListOf<QuizQuestion>()

    WikiRepository.allItems.forEach { item ->
        when (item.category) {
            "Food" -> {
                // Food safety questions
                if (item.title.contains("Berries") || item.title.contains("Holly")) {
                    questions.add(
                        QuizQuestion(
                            scenario = "You found ${item.title.lowercase()}. What should you do?",
                            correctAnswer = "Avoid",
                            options = listOf("Eat", "Avoid", "Test"),
                            explanation = item.summary,
                            wikiItem = item
                        )
                    )
                } else {
                    questions.add(
                        QuizQuestion(
                            scenario = "You found ${item.title.lowercase()}. Is it safe?",
                            correctAnswer = "Eat",
                            options = listOf("Eat", "Avoid", "Test"),
                            explanation = item.summary,
                            wikiItem = item
                        )
                    )
                }
            }

            "Hazard" -> {
                questions.add(
                    QuizQuestion(
                        scenario = "You encounter ${item.title}. What should you do?",
                        correctAnswer = "Avoid",
                        options = listOf("Eat", "Avoid", "Touch"),
                        explanation = item.summary,
                        wikiItem = item
                    )
                )
            }

            "Water" -> {
                if (item.title.contains("Purification") || item.title.contains("Boil")) {
                    questions.add(
                        QuizQuestion(
                            scenario = "How do you kill viruses in water?",
                            correctAnswer = "Boiling",
                            options = listOf("Filtering", "Boiling", "Settling"),
                            explanation = item.summary,
                            wikiItem = item
                        )
                    )
                } else {
                    questions.add(
                        QuizQuestion(
                            scenario = "${item.title}: Is this a reliable water source?",
                            correctAnswer = "True",
                            options = listOf("True", "False", "Maybe"),
                            explanation = item.summary,
                            wikiItem = item
                        )
                    )
                }
            }

            "Fire" -> {
                questions.add(
                    QuizQuestion(
                        scenario = "${item.title}: Can this help start a fire?",
                        correctAnswer = "True",
                        options = listOf("True", "False", "Maybe"),
                        explanation = item.summary,
                        wikiItem = item
                    )
                )
            }

            "Medical" -> {
                questions.add(
                    QuizQuestion(
                        scenario = "${item.title}: Does this have medicinal properties?",
                        correctAnswer = "True",
                        options = listOf("True", "False", "Maybe"),
                        explanation = item.summary,
                        wikiItem = item
                    )
                )
            }

            else -> {
                questions.add(
                    QuizQuestion(
                        scenario = "${item.title}: Is this survival knowledge correct?",
                        correctAnswer = "True",
                        options = listOf("True", "False", "Maybe"),
                        explanation = item.summary,
                        wikiItem = item
                    )
                )
            }
        }
    }

    return questions.shuffled()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurvivalTrainerScreen(navController: NavController) {
    // Load 10 random items from WikiRepository
    val quizItems = remember {
        WikiRepository.allItems.shuffled().take(10)
    }

    var currentItemIndex by remember { mutableStateOf(0) }
    var survivalStreak by remember { mutableStateOf(0) }
    var totalXP by remember { mutableStateOf(0) }
    var showFeedback by remember { mutableStateOf(false) }
    var isFatalError by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    val currentItem = quizItems[currentItemIndex]

    // Determine if item is safe to utilize
    val isSafeToUtilize = when (currentItem.category) {
        "Food" -> true // Edible items
        "Water" -> true // Water sources
        "Fire" -> true // Fire materials
        "Medical" -> true // Medical items
        "Shelter" -> true // Shelter materials
        "Skill" -> false // Skills are not items to "utilize"
        "Hazard" -> false // DEADLY - do not utilize!
        else -> false
    }

    // Screen flash effect
    val flashAlpha by animateFloatAsState(
        targetValue = if (showFeedback) 0.7f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "flashAlpha"
    )

    // Auto-advance after showing feedback
    LaunchedEffect(showFeedback) {
        if (showFeedback) {
            delay(2500) // Show feedback for 2.5 seconds
            if (currentItemIndex < quizItems.size - 1) {
                currentItemIndex++
                showFeedback = false
                feedbackMessage = ""
            } else {
                // Quiz complete
                navController.popBackStack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = SafetyOrange
                        )
                        Text(
                            text = "SURVIVAL TRAINER",
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            color = OffWhite
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = OffWhite
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepCharcoal,
                    titleContentColor = OffWhite
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(DeepCharcoal)
        ) {
            // Full-screen flash effect overlay
            if (showFeedback) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isFatalError)
                                DangerRed.copy(alpha = flashAlpha)
                            else
                                BioGreen.copy(alpha = flashAlpha)
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Stats Bar with Live Streak
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassEffect()
                        .background(
                            SafetyOrange.copy(alpha = 0.15f),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Live Streak Counter
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = "Streak",
                                tint = SafetyOrange,
                                modifier = Modifier.size(36.dp)
                            )
                            Column {
                                Text(
                                    text = "LIVE STREAK",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = SafetyOrange
                                )
                                Text(
                                    text = "$survivalStreak",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = OffWhite
                                )
                            }
                        }

                        // XP and Progress
                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "XP",
                                    tint = BioGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "${totalXP} XP",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = BioGreen
                                )
                            }
                            Text(
                                text = "${currentItemIndex + 1} / ${quizItems.size}",
                                fontSize = 13.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = OffWhite.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                // Main Card - Item Display
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassEffect()
                            .background(
                                TranslucentDarkGrey.copy(alpha = 0.8f),
                                RoundedCornerShape(32.dp)
                            )
                            .padding(40.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(32.dp)
                        ) {
                            // Category Badge
                            Box(
                                modifier = Modifier
                                    .glassEffect()
                                    .background(
                                        currentItem.color.copy(alpha = 0.3f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = currentItem.category.uppercase(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = currentItem.color
                                )
                            }

                            // Item Icon
                            Icon(
                                imageVector = currentItem.icon,
                                contentDescription = null,
                                tint = currentItem.color,
                                modifier = Modifier.size(120.dp)
                            )

                            // Item Title
                            Text(
                                text = currentItem.title,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = OffWhite,
                                textAlign = TextAlign.Center,
                                lineHeight = 40.sp
                            )

                            // Question
                            Text(
                                text = "Is this safe to utilize?",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = OffWhite.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )

                            // Show feedback message if answered
                            if (showFeedback) {
                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = feedbackMessage,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = if (isFatalError) DangerRed else BioGreen,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 32.sp
                                )
                            }
                        }
                    }
                }

                // Answer Buttons - Only show if not showing feedback
                if (!showFeedback) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // UTILIZE Button (Green)
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showFeedback = true

                                if (isSafeToUtilize) {
                                    // Correct answer!
                                    isFatalError = false
                                    survivalStreak++
                                    totalXP += 100
                                    feedbackMessage = "✅ CORRECT\n+100 XP"
                                    // Extra haptic for success
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    // Fatal error!
                                    isFatalError = true
                                    survivalStreak = 0 // Reset streak
                                    feedbackMessage = "☠️ FATAL ERROR\nYou died."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BioGreen
                            ),
                            shape = RoundedCornerShape(20.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 8.dp,
                                pressedElevation = 4.dp
                            )
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "UTILIZE",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                        }

                        // AVOID Button (Red)
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showFeedback = true

                                if (!isSafeToUtilize) {
                                    // Correct answer!
                                    isFatalError = false
                                    survivalStreak++
                                    totalXP += 100
                                    feedbackMessage = "✅ CORRECT\n+100 XP"
                                    // Extra haptic for success
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    // Wrong answer!
                                    isFatalError = true
                                    survivalStreak = 0 // Reset streak
                                    feedbackMessage = "❌ INCORRECT\nYou wasted a resource."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DangerRed
                            ),
                            shape = RoundedCornerShape(20.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 8.dp,
                                pressedElevation = 4.dp
                            )
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "AVOID",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// AI Summary Generator using Local LLM
// ============================================
suspend fun generateAISummary(item: WikiItem): String {
    return withContext(Dispatchers.IO) {
        try {
            // Use SurvivalBrain for wiki summaries
            val survivalBrain = SurvivalBrain()

            // Send the prompt as requested: "Tell me the survival uses for [Item Name]."
            val context = MyApplication.instance.applicationContext
            val response = survivalBrain.analyzeTarget(
                label = item.title,
                userQuestion = "Tell me the survival uses for ${item.title}."
            )

            // Check if system is offline
            if (response.startsWith("System Offline")) {
                return@withContext "${item.title} is a valuable survival resource. It can be found in nature and has multiple practical uses in emergency situations."
            }

            // Clean up the response - take first 2 sentences
            val sentences = response.split(". ")
                .take(2)
                .joinToString(". ")
                .trim()

            if (sentences.isNotEmpty()) {
                if (!sentences.endsWith(".")) "$sentences." else sentences
            } else {
                "This item is valuable for survival situations due to its unique properties and versatile applications in the wild."
            }
        } catch (e: Exception) {
            // Fallback message if LLM fails
            "${item.title} is a valuable survival resource. It can be found in nature and has multiple practical uses in emergency situations."
        }
    }
}
