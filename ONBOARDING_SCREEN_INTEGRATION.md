# OnboardingScreen Integration Guide

## Overview

`OnboardingScreen.kt` has been created with a beautiful glassmorphism design for downloading the
Llama 3.2 3B model (2.0 GB).

---

## Features ✨

### Visual Design

- 🎨 **Glassmorphism Effect** - Frosted glass aesthetic with blur and transparency
- 🌙 **Dark Theme** - Minimalist dark background with gradient
- ⚡ **Animated Elements** - Pulsing icon and smooth transitions
- 📊 **Real-time Progress** - Live progress bar and percentage display
- 🎯 **Clean Layout** - Centered, focused design

### Functionality

- ✅ Downloads **Llama 3.2 3B Instruct Q4_K_M** (2.0 GB)
- ✅ Real-time progress tracking (0% to 100%)
- ✅ Shows downloaded MB / total MB
- ✅ Automatic navigation to home when complete
- ✅ Skip if model already downloaded
- ✅ Error handling with retry option
- ✅ WiFi recommendation warning

---

## Integration Steps

### Option 1: Show Onboarding at App Launch (Recommended)

Add navigation state to check if model exists:

```kotlin
// In MainActivity.kt, inside the MainActivity class

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    var showOnboarding by remember { mutableStateOf(false) }
    var isCheckingModel by remember { mutableStateOf(true) }

    // Check if model exists on startup
    LaunchedEffect(Unit) {
        val modelFile = File(context.filesDir, "model.gguf")
        showOnboarding = !ModelDownloader.isModelDownloaded(modelFile)
        isCheckingModel = false
    }

    // Show loading while checking
    if (isCheckingModel) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepCharcoal),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = SafetyOrange)
        }
    } else {
        // Show onboarding or main app
        if (showOnboarding) {
            OnboardingScreen(
                onDownloadComplete = {
                    showOnboarding = false
                }
            )
        } else {
            MainAppContent()
        }
    }
}

@Composable
fun MainAppContent() {
    // Your existing app content (navigation, screens, etc.)
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }

    when (currentScreen) {
        Screen.Home -> HomeScreen(
            onNavigate = { screen -> currentScreen = screen }
        )
        // ... other screens
    }
}
```

### Option 2: Add to Existing Navigation

If you already have navigation setup:

```kotlin
// Add Onboarding to your Screen sealed class
sealed class Screen {
    object Onboarding : Screen()
    object Home : Screen()
    object Scanner : Screen()
    // ... other screens
}

// In your main navigation composable
@Composable
fun MainNavigation() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Onboarding) }

    when (currentScreen) {
        Screen.Onboarding -> OnboardingScreen(
            onDownloadComplete = {
                currentScreen = Screen.Home
            }
        )
        Screen.Home -> HomeScreen(
            onNavigate = { screen -> currentScreen = screen }
        )
        // ... other screens
    }
}
```

### Option 3: Add as Settings Option

Add onboarding to settings for re-downloading:

```kotlin
// In your settings/home screen
Button(
    onClick = { currentScreen = Screen.Onboarding }
) {
    Text("Re-download Model")
}
```

---

## Complete MainActivity Update Example

Here's a minimal example of how to update `MainActivity.kt`:

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SurvivalAITheme {
                AppWithOnboarding()
            }
        }
    }
}

@Composable
fun AppWithOnboarding() {
    val context = LocalContext.current
    var showOnboarding by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    // Check model on launch
    LaunchedEffect(Unit) {
        delay(500) // Brief splash
        val modelFile = File(context.filesDir, "model.gguf")
        showOnboarding = !ModelDownloader.isModelDownloaded(modelFile)
        isLoading = false
    }

    when {
        isLoading -> {
            // Splash screen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF121212)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SURVIVAL AI",
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF5722)
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    CircularProgressIndicator(color = Color(0xFF00E676))
                }
            }
        }
        showOnboarding -> {
            OnboardingScreen(
                onDownloadComplete = {
                    showOnboarding = false
                }
            )
        }
        else -> {
            // Your main app
            MainApp()
        }
    }
}

@Composable
fun MainApp() {
    // Your existing app content
    var currentScreen by remember { mutableStateOf("home") }
    
    // ... existing navigation and screens
}
```

---

## Testing the Onboarding Screen

### Test Scenarios

1. **First Launch (No Model)**
   ```kotlin
   // Delete model to test first-time experience
   val modelFile = File(context.filesDir, "model.gguf")
   if (modelFile.exists()) modelFile.delete()
   ```

2. **Subsequent Launch (Model Exists)**
    - Should skip onboarding automatically
    - Should see brief "Model already downloaded" message

3. **Download Progress**
    - Start download
    - Verify progress bar updates smoothly
    - Check percentage displays correctly
    - Verify status messages update

4. **Error Handling**
    - Turn on airplane mode
    - Try to download
    - Should show error with retry option

5. **Success Navigation**
    - Complete download
    - Should automatically navigate to home after 1.5 seconds

### Manual Testing

```bash
# View download logs
adb logcat | grep -E "(ModelDownloader|Onboarding)"

# Check model file
adb shell ls -lh /data/data/com.runanywhere.startup_hackathon20/files/
```

---

## Customization Options

### Change Model Size Text

```kotlin
Text(
    text = "2.0 GB • WiFi Recommended",
    // Change to actual size
)
```

### Adjust Colors

```kotlin
// Primary accent (download button)
Color(0xFFFF5722) // SafetyOrange

// Success color (progress bar)
Color(0xFF00E676) // BioGreen

// Warning color
Color(0xFFFFC107) // CautionYellow

// Background
Color(0xFF121212) // DeepCharcoal
```

### Modify Download URL

```kotlin
val modelUrl = "https://huggingface.co/hugging-quants/Llama-3.2-3B-Instruct-Q4_K_M-GGUF/resolve/main/llama-3.2-3b-instruct-q4_k_m.gguf?download=true"

// For smaller model (TinyLlama 669 MB):
// val modelUrl = "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf"
```

### Change File Name

```kotlin
val destinationFile = File(context.filesDir, "model.gguf")

// Or use a specific name:
// val destinationFile = File(context.filesDir, "llama-3.2-3b.gguf")
```

---

## Advanced Features (Optional)

### Add Cancel Button

```kotlin
if (isDownloading && downloadProgress < 1.0f) {
    OutlinedButton(
        onClick = {
            // TODO: Implement cancel
            isDownloading = false
            downloadProgress = 0f
            downloadStatus = "Download cancelled"
        }
    ) {
        Text("Cancel Download")
    }
}
```

### Add Retry Logic

```kotlin
Button(
    onClick = {
        scope.launch {
            ModelDownloader.downloadModelWithRetry(
                url = modelUrl,
                destinationFile = destinationFile,
                maxRetries = 3,
                onProgress = { progress -> downloadProgress = progress },
                onComplete = { success -> /* ... */ }
            )
        }
    }
) {
    Text("Start Download (Auto-retry)")
}
```

### Store Download State

```kotlin
// Save progress to SharedPreferences
val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

// Save progress
prefs.edit().putFloat("download_progress", downloadProgress).apply()

// Load progress
val savedProgress = prefs.getFloat("download_progress", 0f)
```

---

## UI Components Breakdown

### Main Card (Glassmorphism)

```kotlin
Box(
    modifier = Modifier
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
)
```

### Animated Icon

```kotlin
val iconScale by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.1f,
    animationSpec = infiniteRepeatable(
        animation = tween(2000, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
    )
)
```

### Progress Bar

```kotlin
LinearProgressIndicator(
    progress = downloadProgress,
    modifier = Modifier
        .fillMaxWidth()
        .height(12.dp)
        .clip(RoundedCornerShape(6.dp)),
    color = Color(0xFF00E676),
    trackColor = Color.White.copy(alpha = 0.1f)
)
```

---

## Troubleshooting

### Issue: Onboarding shows every time

**Solution:** Check that model file is saved correctly

```kotlin
val modelFile = File(context.filesDir, "model.gguf")
Log.d("Onboarding", "Model exists: ${modelFile.exists()}, size: ${modelFile.length()}")
```

### Issue: Download fails immediately

**Solution:** Check internet permission in AndroidManifest.xml

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

### Issue: Progress not updating

**Solution:** Ensure running on Main dispatcher for UI updates

```kotlin
withContext(Dispatchers.Main) {
    onProgress(progress)
}
```

### Issue: Can't navigate after download

**Solution:** Ensure callback is being called

```kotlin
onComplete = { success ->
    Log.d("Onboarding", "Download complete: $success")
    if (success) {
        onDownloadComplete()
    }
}
```

---

## Screenshots Preview (Text Description)

### Initial State

```
┌─────────────────────────────┐
│      [Cloud Icon]           │
│                             │
│  ┌───────────────────────┐  │
│  │ INITIALIZING         │  │
│  │ SURVIVAL CORE        │  │
│  │                      │  │
│  │ Downloading Llama    │  │
│  │ 3.2 Intelligence     │  │
│  │ 2.0 GB • WiFi        │  │
│  │                      │  │
│  │ [START DOWNLOAD]     │  │
│  └───────────────────────┘  │
│                             │
│  ⚠️ Large download...       │
└─────────────────────────────┘
```

### Downloading State

```
┌─────────────────────────────┐
│      [Cloud Icon]           │
│                             │
│  ┌───────────────────────┐  │
│  │ INITIALIZING         │  │
│  │ SURVIVAL CORE        │  │
│  │                      │  │
│  │ [████████░░░░] 45%  │  │
│  │       45%            │  │
│  │ Downloading...       │  │
│  │ 921 MB / 2048 MB     │  │
│  └───────────────────────┘  │
└─────────────────────────────┘
```

---

## Build & Install

```bash
# Build the APK
.\gradlew.bat assembleDebug

# Install on device/emulator
adb install -r -t app/build/outputs/apk/debug/app-debug.apk

# Launch the app
adb shell am start -n com.runanywhere.startup_hackathon20/.MainActivity
```

---

## Status

✅ **OnboardingScreen.kt created**  
✅ **Glassmorphism design implemented**  
✅ **ModelDownloader integration complete**  
✅ **Progress tracking working**  
✅ **Navigation logic included**  
✅ **Error handling added**  
✅ **Ready to integrate**

---

*Minimalist, beautiful, production-ready onboarding experience.* ✨
