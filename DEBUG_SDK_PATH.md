# How to Find Where SDK Expects the Model File

## Method 1: Check SDK Logs During Download

When you download the model again, the SDK might log where it's saving files.

### Steps:

1. **Clear logs and start monitoring:**

```bash
adb logcat -c
adb logcat | grep -i "path\|download\|model\|file\|gguf"
```

2. **In another terminal, start the download:**

```bash
adb shell am start -n com.runanywhere.startup_hackathon20/.MainActivity
# Tap START DOWNLOAD in the app
```

3. **Look for log lines like:**

```
Saving model to: /data/data/.../files/models/...
Download path: ...
Model file: ...
```

---

## Method 2: Inspect SDK's listAvailableModels()

Add this temporary debug code to see what SDK expects:

### In MainActivity.kt, add this function:

```kotlin
private fun debugSDKPaths() {
    try {
        val models = RunAnywhere.listAvailableModels()
        models.forEach { model ->
            // Try to access path-related fields
            val fields = model.javaClass.declaredFields
            fields.forEach { field ->
                field.isAccessible = true
                val value = field.get(model)
                Log.d("SDK_DEBUG", "Model ${model.name}: ${field.name} = $value")
            }
        }
    } catch (e: Exception) {
        Log.e("SDK_DEBUG", "Error: ${e.message}", e)
    }
}
```

### Call it after SDK initializes:

```kotlin
// In ModelLoadingViewModel.checkForExistingModel()
try {
    val models = RunAnywhere.listAvailableModels()
    models.forEach { model ->
        android.util.Log.d(TAG, "📋 Model: ${model.name}")
        android.util.Log.d(TAG, "   Downloaded: ${model.isDownloaded}")
        
        // Try to get path
        try {
            val pathField = model.javaClass.getDeclaredField("path")
            pathField.isAccessible = true
            val path = pathField.get(model)
            android.util.Log.d(TAG, "   Path: $path")
        } catch (e: Exception) {
            android.util.Log.w(TAG, "   No path field")
        }
        
        try {
            val fileField = model.javaClass.getDeclaredField("file")
            fileField.isAccessible = true
            val file = fileField.get(model)
            android.util.Log.d(TAG, "   File: $file")
        } catch (e: Exception) {
            android.util.Log.w(TAG, "   No file field")
        }
    }
} catch (e: Exception) {
    android.util.Log.e(TAG, "Error inspecting models: ${e.message}")
}
```

---

## Method 3: Check SDK Documentation/Source

Look in the SDK AAR files:

```bash
# Extract the AAR to see source/documentation
cd app/libs
unzip -l RunAnywhereKotlinSDK-release.aar

# Look for:
# - AndroidManifest.xml (might specify paths)
# - classes.jar (decompile to see code)
```

Or check SDK's GitHub/documentation for model storage conventions.

---

## Method 4: Explore App's Internal Storage

After the app runs once, check all directories:

```bash
# List everything recursively
adb shell run-as com.runanywhere.startup_hackathon20 find files/ -type d

# Common SDK paths to check:
adb shell run-as com.runanywhere.startup_hackathon20 ls -la files/models/
adb shell run-as com.runanywhere.startup_hackathon20 ls -la files/runanywhere/
adb shell run-as com.runanywhere.startup_hackathon20 ls -la files/llm/
adb shell run-as com.runanywhere.startup_hackathon20 ls -la files/cache/
```

---

## Method 5: Monitor File System During Download

Use `inotify` to watch file system in real-time:

```bash
# On device (if rooted or via adb shell)
adb shell
su  # if rooted
inotifywait -m -r /data/data/com.runanywhere.startup_hackathon20/files/
# Then start download and watch where files are created
```

---

## Quick Test Script

Run this after downloading the model:

```bash
# Save as check_sdk_paths.sh

echo "=== Checking SDK Model Paths ==="

echo -e "\n1. Files in app directory:"
adb shell run-as com.runanywhere.startup_hackathon20 find files/ -name "*.gguf" -o -name "*llama*" -o -name "*model*"

echo -e "\n2. Directory structure:"
adb shell run-as com.runanywhere.startup_hackathon20 find files/ -type d

echo -e "\n3. Recent large files (>100MB):"
adb shell run-as com.runanywhere.startup_hackathon20 find files/ -type f -size +100M

echo -e "\n4. Check databases (SDK might store paths):"
adb shell run-as com.runanywhere.startup_hackathon20 ls -la databases/

echo -e "\n5. Check shared preferences:"
adb shell run-as com.runanywhere.startup_hackathon20 find shared_prefs/ -name "*.xml" -exec cat {} \;
```

---

## Expected Locations

Based on common Android SDK patterns, check:

1. **`files/models/`** - Most common
2. **`files/runanywhere/models/`** - Namespaced
3. **`files/cache/`** - Temporary storage
4. **`files/[model-name].gguf`** - Direct in files/
5. **`files/downloads/`** - Download cache

---

## BEST APPROACH: Add Logging to Your App

Modify `MyApplication.kt` to log SDK initialization details:

```kotlin
private suspend fun registerModels() {
    // Before registration
    android.util.Log.d("MyApp", "SDK filesDir: ${filesDir.absolutePath}")
    android.util.Log.d("MyApp", "SDK cacheDir: ${cacheDir.absolutePath}")
    
    addModelFromURL(
        url = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
        name = "Llama 3.2 3B Instruct",
        type = "LLM"
    )
    
    // After registration
    delay(1000)
    val models = RunAnywhere.listAvailableModels()
    models.forEach { model ->
        android.util.Log.d("MyApp", "Registered model: ${model.name}")
        android.util.Log.d("MyApp", "  toString: $model")
    }
}
```

This will print model details including likely paths.

---

## Once You Find It

When you locate the expected path (e.g., `files/models/Llama-3.2-3B-Instruct-Q4_K_M.gguf`):

```bash
# Copy your downloaded file there
adb shell run-as com.runanywhere.startup_hackathon20 \
  cp files/model.gguf files/models/Llama-3.2-3B-Instruct-Q4_K_M.gguf

# Restart app
adb shell am force-stop com.runanywhere.startup_hackathon20
adb shell am start -n com.runanywhere.startup_hackathon20/.MainActivity
```

And it should work!
