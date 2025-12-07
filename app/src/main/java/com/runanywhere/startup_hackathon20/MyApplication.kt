package com.runanywhere.startup_hackathon20

import android.app.Application
import android.util.Log
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.data.models.SDKEnvironment
import com.runanywhere.sdk.public.extensions.addModelFromURL
import com.runanywhere.sdk.public.extensions.listAvailableModels
import com.runanywhere.sdk.llm.llamacpp.LlamaCppServiceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MyApplication : Application() {

    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized = _isSdkInitialized.asStateFlow()

    companion object {
        lateinit var instance: MyApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Initialize SDK asynchronously
        GlobalScope.launch(Dispatchers.IO) {
            initializeSDK()
        }
    }

    private suspend fun initializeSDK() {
        try {
            // Step 1: Initialize SDK
            RunAnywhere.initialize(
                context = this@MyApplication,
                apiKey = "dev",  // Any string works in dev mode
                environment = SDKEnvironment.DEVELOPMENT
            )

            // Step 2: Register LLM Service Provider
            LlamaCppServiceProvider.register()

            // Step 3: Register Models
            registerModels()

            // Step 4: Check if model file exists and initialize it
            val modelsDir = java.io.File(filesDir, "models")
            val modelFile = java.io.File(modelsDir, "Llama-3.2-3B-Instruct-Q4_K_M.gguf")

            if (modelFile.exists() && modelFile.length() > 1_800_000_000L) {
                try {
                    Log.d("MyApp", "🔧 Found model file, initializing LlamaCpp directly...")

                    // Initialize LlamaCpp provider with model path
                    val llamaCppClass =
                        Class.forName("com.runanywhere.sdk.llm.llamacpp.LlamaCppServiceProvider")
                    val initMethod = llamaCppClass.getMethod(
                        "initialize",
                        android.content.Context::class.java,
                        String::class.java
                    )
                    initMethod.invoke(null, this@MyApplication, modelFile.absolutePath)

                    Log.i("MyApp", "✅ LlamaCpp initialized with model!")
                } catch (e: Exception) {
                    Log.w("MyApp", "Direct init failed: ${e.message}")
                    // Fallback: scan for models
                    RunAnywhere.scanForDownloadedModels()
                }
            } else {
                // No model file, just scan
                RunAnywhere.scanForDownloadedModels()
            }

            Log.i("MyApp", "SDK initialized successfully")
            _isSdkInitialized.value = true

        } catch (e: Exception) {
            Log.e("MyApp", "SDK initialization failed: ${e.message}")
        }
    }

    private suspend fun registerModels() {
        // Log app directories
        Log.d("MyApp", "=== SDK PATHS DEBUG ===")
        Log.d("MyApp", "filesDir: ${filesDir.absolutePath}")
        Log.d("MyApp", "cacheDir: ${cacheDir.absolutePath}")

        // Llama 3.2 3B - High quality model for object identification and analysis
        // Better performance for Scanner, Wiki summaries, and Trainer
        addModelFromURL(
            url = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            name = "Llama 3.2 3B Instruct",
            type = "LLM"
        )

        Log.i("MyApp", "✅ Registered Llama 3.2 3B model for better object identification")

        // Debug: Print model details
        kotlinx.coroutines.delay(1000)
        try {
            val models = listAvailableModels()

            Log.d("MyApp", "=== REGISTERED MODELS (count: ${models.size}) ===")

            models.forEachIndexed { index, model ->
                Log.d("MyApp", "Model #${index + 1}:")
                Log.d("MyApp", "  name: ${model.name}")
                Log.d("MyApp", "  isDownloaded: ${model.isDownloaded}")

                // Print ALL fields using reflection to find path
                val modelClass = model.javaClass
                modelClass.declaredFields.forEach { field ->
                    try {
                        field.isAccessible = true
                        val value = field.get(model)
                        Log.d("MyApp", "  ${field.name} = $value")
                    } catch (e: Exception) {
                        // Skip inaccessible fields
                    }
                }

                Log.d("MyApp", "  [toString]: $model")
                Log.d("MyApp", "---")
            }
        } catch (e: Exception) {
            Log.e("MyApp", "Error inspecting models: ${e.message}", e)
            e.printStackTrace()
        }
    }
}
