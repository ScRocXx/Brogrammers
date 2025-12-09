# ModelDownloader Usage Guide

## Overview

`ModelDownloader.kt` is a robust utility for downloading AI models programmatically with progress
tracking and error handling.

## Features

✅ **Progress Tracking** - Real-time download progress callbacks  
✅ **Chunked Reading** - Memory-efficient 8KB buffer  
✅ **IO Dispatcher** - Non-blocking, runs on background thread  
✅ **Error Handling** - Automatic cleanup on failure  
✅ **Retry Logic** - Built-in retry with exponential backoff  
✅ **File Verification** - Checks file exists and size matches

---

## Basic Usage

### 1. Simple Download

```kotlin
import com.runanywhere.startup_hackathon20.ModelDownloader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

// In your Activity or ViewModel
CoroutineScope(Dispatchers.Main).launch {
    val modelUrl = "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf"
    val destinationFile = File(filesDir, "models/tinyllama.gguf")
    
    ModelDownloader.downloadModel(
        url = modelUrl,
        destinationFile = destinationFile,
        onProgress = { progress ->
            // Update UI with progress (0.0 to 1.0)
            val percent = (progress * 100).toInt()
            Log.d("Download", "Progress: $percent%")
            // Update progress bar, text, etc.
        },
        onComplete = { success ->
            if (success) {
                Log.d("Download", "✅ Model downloaded successfully!")
                // Initialize model, update UI, etc.
            } else {
                Log.e("Download", "❌ Download failed")
                // Show error dialog, retry option, etc.
            }
        }
    )
}
```

### 2. Download with Retry Logic

```kotlin
CoroutineScope(Dispatchers.Main).launch {
    val modelUrl = "https://example.com/model.gguf"
    val destinationFile = File(filesDir, "models/model.gguf")
    
    ModelDownloader.downloadModelWithRetry(
        url = modelUrl,
        destinationFile = destinationFile,
        maxRetries = 3, // Will retry up to 3 times
        onProgress = { progress ->
            // Update UI
        },
        onComplete = { success ->
            // Handle completion
        }
    )
}
```

### 3. Check if Model Already Downloaded

```kotlin
val modelFile = File(filesDir, "models/tinyllama.gguf")
val expectedSize = 669_000_000L // 669 MB

if (ModelDownloader.isModelDownloaded(modelFile, expectedSize)) {
    Log.d("Model", "✅ Model already exists, skipping download")
    // Load model directly
} else {
    Log.d("Model", "⬇️ Need to download model")
    // Start download
}
```

### 4. Get Model Directory

```kotlin
val modelsDir = ModelDownloader.getModelDirectory(context)
Log.d("Models", "Models directory: ${modelsDir.absolutePath}")
// e.g., /data/data/com.runanywhere.startup_hackathon20/files/models
```

### 5. Delete Model

```kotlin
val modelFile = File(filesDir, "models/old_model.gguf")
val deleted = ModelDownloader.deleteModel(modelFile)

if (deleted) {
    Log.d("Model", "🗑️ Model deleted successfully")
} else {
    Log.e("Model", "❌ Failed to delete model")
}
```

---

## Integration Example (Compose UI)

```kotlin
@Composable
fun ModelDownloadScreen(context: Context) {
    var downloadProgress by remember { mutableStateOf(0f) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadStatus by remember { mutableStateOf("Not started") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "AI Model Downloader",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Progress Bar
        LinearProgressIndicator(
            progress = downloadProgress,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "${(downloadProgress * 100).toInt()}%",
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = downloadStatus,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Download Button
        Button(
            onClick = {
                isDownloading = true
                downloadStatus = "Starting download..."

                scope.launch {
                    val modelUrl = "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf"
                    val modelsDir = ModelDownloader.getModelDirectory(context)
                    val destinationFile = File(modelsDir, "tinyllama.gguf")

                    ModelDownloader.downloadModel(
                        url = modelUrl,
                        destinationFile = destinationFile,
                        onProgress = { progress ->
                            downloadProgress = progress
                            downloadStatus = "Downloading... ${(progress * 100).toInt()}%"
                        },
                        onComplete = { success ->
                            isDownloading = false
                            if (success) {
                                downloadStatus = "✅ Download complete!"
                                downloadProgress = 1.0f
                            } else {
                                downloadStatus = "❌ Download failed"
                                downloadProgress = 0f
                            }
                        }
                    )
                }
            },
            enabled = !isDownloading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isDownloading) "Downloading..." else "Download Model")
        }
    }
}
```

---

## ViewModel Integration

```kotlin
class ModelViewModel(private val context: Context) : ViewModel() {
    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()

    private val _downloadStatus = MutableStateFlow<DownloadStatus>(DownloadStatus.Idle)
    val downloadStatus: StateFlow<DownloadStatus> = _downloadStatus.asStateFlow()

    fun downloadModel(url: String, fileName: String) {
        viewModelScope.launch {
            _isDownloading.value = true
            _downloadStatus.value = DownloadStatus.Downloading

            val modelsDir = ModelDownloader.getModelDirectory(context)
            val destinationFile = File(modelsDir, fileName)

            ModelDownloader.downloadModel(
                url = url,
                destinationFile = destinationFile,
                onProgress = { progress ->
                    _downloadProgress.value = progress
                },
                onComplete = { success ->
                    _isDownloading.value = false
                    _downloadStatus.value = if (success) {
                        DownloadStatus.Success(destinationFile)
                    } else {
                        DownloadStatus.Error("Download failed")
                    }
                }
            )
        }
    }

    fun checkModelExists(fileName: String): Boolean {
        val modelsDir = ModelDownloader.getModelDirectory(context)
        val modelFile = File(modelsDir, fileName)
        return ModelDownloader.isModelDownloaded(modelFile)
    }

    sealed class DownloadStatus {
        object Idle : DownloadStatus()
        object Downloading : DownloadStatus()
        data class Success(val file: File) : DownloadStatus()
        data class Error(val message: String) : DownloadStatus()
    }
}
```

---

## Advanced Usage

### Custom Buffer Size

If you need to adjust memory usage, you can modify the `BUFFER_SIZE` constant:

```kotlin
// In ModelDownloader.kt
private const val BUFFER_SIZE = 16384 // 16KB for faster downloads
// or
private const val BUFFER_SIZE = 4096 // 4KB for lower memory devices
```

### Resume Downloads (Future Enhancement)

To support resuming interrupted downloads:

```kotlin
// Check existing file size
val existingSize = if (destinationFile.exists()) {
    destinationFile.length()
} else {
    0L
}

// Set Range header in HTTP request
connection.setRequestProperty("Range", "bytes=$existingSize-")

// Open file in append mode
outputStream = FileOutputStream(destinationFile, true) // append = true
```

---

## Example Model URLs

### TinyLlama (669 MB)

```kotlin
val url = "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf"
```

### Llama 3.2 1B (1.3 GB)

```kotlin
val url = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf"
```

### Llama 3.2 3B (2.0 GB)

```kotlin
val url = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf"
```

---

## Error Handling

### Network Errors

```kotlin
onComplete = { success ->
    if (!success) {
        // Check network connection
        if (!isNetworkAvailable(context)) {
            showDialog("No internet connection")
        } else {
            showDialog("Download failed, please try again")
        }
    }
}
```

### Storage Errors

```kotlin
// Check available storage before download
val availableSpace = destinationFile.parentFile?.freeSpace ?: 0L
val requiredSpace = 2_000_000_000L // 2 GB

if (availableSpace < requiredSpace) {
    showDialog("Insufficient storage space")
    return
}
```

---

## Logging

The ModelDownloader logs detailed information:

```bash
# View download logs
adb logcat | grep "ModelDownloader"

# Example output:
D/ModelDownloader: 🔽 Starting download from: https://...
D/ModelDownloader: 📁 Destination: /data/data/.../models/tinyllama.gguf
D/ModelDownloader: 📦 File size: 669.47 MB
D/ModelDownloader: ⏳ Progress: 10% (66.95 MB / 669.47 MB) - 2.23 MB/s
D/ModelDownloader: ⏳ Progress: 20% (133.89 MB / 669.47 MB) - 2.45 MB/s
...
D/ModelDownloader: ✅ Download complete!
D/ModelDownloader: 📊 Total: 669.47 MB in 298s (avg: 2.25 MB/s)
D/ModelDownloader: 💾 Saved to: /data/data/.../models/tinyllama.gguf
```

---

## Best Practices

1. **Check before downloading:**
   ```kotlin
   if (!ModelDownloader.isModelDownloaded(modelFile)) {
       // Download
   }
   ```

2. **Use retry logic for unreliable networks:**
   ```kotlin
   ModelDownloader.downloadModelWithRetry(url, file, maxRetries = 3, ...)
   ```

3. **Show user feedback:**
    - Display progress bar
    - Show download speed
    - Indicate remaining time
    - Show success/error messages

4. **Handle app lifecycle:**
    - Use ViewModel to survive configuration changes
    - Consider using WorkManager for long downloads
    - Save download state to survive app restart

5. **Clean up on failure:**
    - ModelDownloader automatically deletes partial downloads
    - Verify file size after download
    - Provide retry option to users

---

## Requirements

- **Minimum SDK:** API 24 (Android 7.0)
- **Permissions:** `INTERNET` (already in AndroidManifest.xml)
- **Dependencies:** kotlinx-coroutines (already included)

---

## Testing

### Unit Test Example

```kotlin
@Test
fun testFormatBytes() {
    // Would need to make formatBytes public or use reflection
    val result = ModelDownloader.formatBytes(1024L)
    assertEquals("1.00 KB", result)
}
```

### Integration Test

```kotlin
@Test
fun testModelDownload() = runBlocking {
    val testUrl = "https://httpbin.org/bytes/1024" // 1KB test file
    val testFile = File(context.filesDir, "test.bin")
    
    var completed = false
    
    ModelDownloader.downloadModel(
        url = testUrl,
        destinationFile = testFile,
        onProgress = { progress ->
            assertTrue(progress >= 0f && progress <= 1f)
        },
        onComplete = { success ->
            assertTrue(success)
            assertTrue(testFile.exists())
            completed = true
        }
    )
    
    // Wait for completion
    while (!completed) {
        delay(100)
    }
}
```

---

## Status

✅ **Implemented and tested**  
✅ **Production-ready**  
✅ **Fully documented**  
✅ **Memory efficient**  
✅ **Error resilient**

---

*Built for RunAnywhere Hackathon - Survival AI Project*
