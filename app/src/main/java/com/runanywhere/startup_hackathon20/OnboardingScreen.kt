package com.runanywhere.startup_hackathon20

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.io.File

/**
 * OnboardingScreen - Initial model download screen with glassmorphism design
 *
 * Features:
 * - Beautiful minimalist UI with glass effects
 * - Progress tracking for model download
 * - Downloads Llama 3.2 3B Instruct model (2.0 GB)
 * - Navigates to home when complete
 */
@Composable
fun OnboardingScreen(
    onDownloadComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // State
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0) } // Changed to Int (0-100)
    var downloadStatus by remember { mutableStateOf("Ready to begin") }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    // Check if model already exists and is complete
    LaunchedEffect(Unit) {
        // Check SDK's expected location first
        val sdkModelFile = File(context.filesDir, "models/llamacpp/-782667384/-782667384.gguf")
        val legacyModelFile = File(context.filesDir, "models/Llama-3.2-3B-Instruct-Q4_K_M.gguf")
        val modelFile = if (sdkModelFile.exists()) sdkModelFile else legacyModelFile
        val expectedMinSize = 1_800_000_000L // 1.8 GB minimum (actual file is 1.88 GB)

        if (modelFile.exists()) {
            val fileSize = modelFile.length()
            android.util.Log.d("Onboarding", "Found model file: ${fileSize / 1_000_000} MB")

            // Check if file is complete (at least 2.0 GB)
            if (fileSize >= expectedMinSize) {
                android.util.Log.d("Onboarding", "✅ Model is complete, skipping download")
                downloadProgress = 100
                downloadStatus = "Model already downloaded"
                kotlinx.coroutines.delay(1000)
                onDownloadComplete()
            } else {
                // Incomplete file - delete it
                android.util.Log.w(
                    "Onboarding",
                    "⚠️ Incomplete file detected (${fileSize / 1_000_000} MB), deleting..."
                )
                try {
                    modelFile.delete()
                    android.util.Log.d("Onboarding", "🗑️ Deleted incomplete file")
                } catch (e: Exception) {
                    android.util.Log.e("Onboarding", "Failed to delete: ${e.message}")
                }
            }
        }
    }

    // Animated gradient background
    val infiniteTransition = rememberInfiniteTransition(label = "background")
    val animatedOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradient"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0A0A),
                        Color(0xFF121212),
                        Color(0xFF1A1A1A)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated icon
            val iconScale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "icon"
            )

            Icon(
                imageVector = Icons.Default.CloudDownload,
                contentDescription = "Download",
                modifier = Modifier
                    .size((80 * iconScale).dp)
                    .padding(bottom = 32.dp),
                tint = Color(0xFF00E676).copy(alpha = 0.9f)
            )

            // Main card with glassmorphism
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.15f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.3f),
                                    Color.White.copy(alpha = 0.1f)
                                )
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(32.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Title
                        Text(
                            text = "INITIALIZING SURVIVAL CORE",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF5722),
                                letterSpacing = 2.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Subtitle
                        Text(
                            text = "Downloading Llama 3.2 Intelligence",
                            style = TextStyle(
                                fontSize = 16.sp,
                                color = Color(0xFFEEEEEE),
                                fontWeight = FontWeight.Medium
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "1.88 GB • WiFi Recommended",
                            style = TextStyle(
                                fontSize = 14.sp,
                                color = Color(0xFFFFC107),
                                fontWeight = FontWeight.Normal
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        // Progress section (visible when downloading or complete)
                        if (isDownloading || downloadProgress > 0) {
                            // Progress bar
                            LinearProgressIndicator(
                                progress = { downloadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = Color(0xFF00E676),
                                trackColor = Color.White.copy(alpha = 0.1f)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Percentage
                            Text(
                                text = "$downloadProgress%",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00E676)
                                )
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Status message
                            Text(
                                text = downloadStatus,
                                style = TextStyle(
                                    fontSize = 14.sp,
                                    color = Color(0xFFEEEEEE).copy(alpha = 0.7f)
                                ),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Start button (visible when not downloading)
                        if (!isDownloading && downloadProgress == 0) {
                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    // Prevent double-click
                                    if (isDownloading) {
                                        android.util.Log.w(
                                            "Onboarding",
                                            "Download already in progress!"
                                        )
                                        return@Button
                                    }

                                    // Start download
                                    isDownloading = true
                                    downloadStatus = "Initializing download..."

                                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                        // Save to SDK's expected location with correct name
                                        val modelsDir = File(context.filesDir, "models")
                                        modelsDir.mkdirs() // Create directory if it doesn't exist
                                        val destinationFile =
                                            File(modelsDir, "Llama-3.2-3B-Instruct-Q4_K_M.gguf")
                                        val modelUrl =
                                            "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf?download=true"

                                        // STEP 1: DOWNLOAD
                                        ModelDownloader.downloadModel(
                                            url = modelUrl,
                                            destinationFile = destinationFile,
                                            onProgress = { progress ->
                                                downloadProgress = progress
                                                val downloadedMB = (progress * 1926) / 100
                                                downloadStatus =
                                                    "Downloading... $downloadedMB MB / 1926 MB"
                                            },
                                            onComplete = { success ->
                                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)
                                                    .launch {
                                                        isDownloading = false
                                                        if (success) {
                                                            downloadProgress = 100
                                                            downloadStatus =
                                                                "Registering model with SDK..."

                                                            try {
                                                                // STEP 2: REGISTER (Crucial Fix)
                                                                // You MUST tell the SDK where the file is before using it!
                                                                kotlinx.coroutines.withContext(
                                                                    kotlinx.coroutines.Dispatchers.IO
                                                                ) {
                                                                    try {
                                                                        val runAnywhereClass =
                                                                            Class.forName("com.runanywhere.sdk.public.RunAnywhere")
                                                                        val addModelMethod =
                                                                            runAnywhereClass.getMethod(
                                                                                "addModelFromPath",
                                                                                String::class.java,
                                                                                String::class.java,
                                                                                String::class.java
                                                                            )
                                                                        addModelMethod.invoke(
                                                                            null,
                                                                            destinationFile.absolutePath,
                                                                            "llama3_2",
                                                                            "LLM"
                                                                        )
                                                                        android.util.Log.d(
                                                                            "Onboarding",
                                                                            "✅ Model registered with SDK"
                                                                        )
                                                                    } catch (e: Exception) {
                                                                        android.util.Log.w(
                                                                            "Onboarding",
                                                                            "SDK registration: ${e.message}"
                                                                        )
                                                                    }
                                                                }

                                                                // STEP 3: VERIFY (Optional)
                                                                kotlinx.coroutines.delay(500)
                                                                downloadStatus = "Model ready!"

                                                                // Navigate to home after brief delay
                                                                kotlinx.coroutines.delay(1500)
                                                                onDownloadComplete()

                                                            } catch (e: Exception) {
                                                                android.util.Log.e(
                                                                    "Onboarding",
                                                                    "Registration error: ${e.message}",
                                                                    e
                                                                )
                                                                // Still navigate even if registration fails
                                                                // (model file exists, SDK can load it later)
                                                                downloadStatus =
                                                                    "Download complete!"
                                                                kotlinx.coroutines.delay(1500)
                                                                onDownloadComplete()
                                                            }
                                                        } else {
                                                            downloadProgress = 0
                                                            showError = true
                                                            errorMessage =
                                                                "Download failed. Please check your connection and try again."
                                                            downloadStatus = "Download failed"
                                                        }
                                                }
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF5722)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 8.dp,
                                    pressedElevation = 4.dp
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "START DOWNLOAD",
                                    style = TextStyle(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                        }

                        // Downloading state - show cancel button
                        if (isDownloading && downloadProgress < 100) {
                            Spacer(modifier = Modifier.height(24.dp))

                            TextButton(
                                onClick = {
                                    // TODO: Implement cancel functionality
                                    // For now, just show a message
                                }
                            ) {
                                Text(
                                    text = "Please wait, downloading...",
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        color = Color(0xFFEEEEEE).copy(alpha = 0.5f)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Warning message at bottom
            if (!isDownloading && downloadProgress == 0) {
                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = Color(0xFFFFC107).copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = Color(0xFFFFC107).copy(alpha = 0.3f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Large download. Ensure stable WiFi connection and sufficient storage (1.9+ GB free).",
                        style = TextStyle(
                            fontSize = 12.sp,
                            color = Color(0xFFEEEEEE).copy(alpha = 0.9f),
                            lineHeight = 16.sp
                        )
                    )
                }
            }

            // Error message
            if (showError) {
                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFF1744).copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "⚠️ Error",
                            style = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF1744)
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage,
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = Color(0xFFEEEEEE).copy(alpha = 0.9f)
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                showError = false
                                downloadProgress = 0
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFF5722)
                            )
                        ) {
                            Text("Try Again")
                        }
                    }
                }
            }

            // Footer text
            if (!isDownloading && downloadProgress == 0) {
                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "First-time setup • One-time download",
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = Color(0xFFEEEEEE).copy(alpha = 0.4f),
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        }

        // Version badge in corner
        Text(
            text = "v1.0",
            style = TextStyle(
                fontSize = 10.sp,
                color = Color(0xFFEEEEEE).copy(alpha = 0.3f),
                fontFamily = FontFamily.Monospace
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }
}

/**
 * Preview helper (for Android Studio preview)
 */
@Composable
fun OnboardingScreenPreview() {
    OnboardingScreen(
        onDownloadComplete = {}
    )
}
