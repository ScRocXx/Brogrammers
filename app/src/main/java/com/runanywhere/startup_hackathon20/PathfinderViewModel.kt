package com.runanywhere.startup_hackathon20

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.listAvailableModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

// Represents the different states of our model loading
enum class ModelStatus {
    NOT_LOADED,
    LOADING,
    READY,
    ERROR
}

class PathfinderViewModel : ViewModel() {

    private val _diagnosis = MutableStateFlow<AiDiagnosis?>(null)
    val diagnosis: StateFlow<AiDiagnosis?> = _diagnosis.asStateFlow()

    private val _userInput = MutableStateFlow("")
    val userInput: StateFlow<String> = _userInput.asStateFlow()

    private val _modelStatus = MutableStateFlow(ModelStatus.NOT_LOADED)
    val modelStatus: StateFlow<ModelStatus> = _modelStatus.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }
    private val modelName = "Llama 3.2 3B Instruct"

    init {
        // This part is correct: Wait for SDK, then launch the loading process.
        viewModelScope.launch {
            MyApplication.instance.isSdkInitialized.first { it }
            loadSurvivalModel()
        }
    }

    private fun loadSurvivalModel() {
        _modelStatus.value = ModelStatus.LOADING
        viewModelScope.launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    val survivalModel = listAvailableModels().find { it.name == modelName }
                    if (survivalModel != null) {
                        if (!survivalModel.isDownloaded) {
                            // This is a blocking call, so it must be in a background thread.
                            RunAnywhere.downloadModel(survivalModel.id).collect{}
                        }
                        RunAnywhere.loadModel(survivalModel.id)
                    } else {
                        false
                    }
                }

                if (success) {
                    _modelStatus.value = ModelStatus.READY
                } else {
                    _diagnosis.value = AiDiagnosis("ERROR", "Model not found", listOf("The required survival model '$modelName' is not registered."))
                    _modelStatus.value = ModelStatus.ERROR
                }

            } catch (e: Exception) {
                _diagnosis.value = AiDiagnosis("ERROR", "Model loading failed", listOf(e.message ?: "Unknown error"))
                _modelStatus.value = ModelStatus.ERROR
            }
        }
    }

    fun onUserInputChange(input: String) {
        _userInput.value = input
    }

    fun getDiagnosis() {
        if (_modelStatus.value != ModelStatus.READY || _userInput.value.isBlank()) return

        viewModelScope.launch {
            try {
                val prompt = """You are a concise, no-nonsense wilderness survival expert. Your analysis must prioritize immediate safety and essential needs. Your response must be only a single, valid JSON object and nothing else.

The JSON object must conform to this exact schema:

{
  "risk_level": "<One of: EXTREME, HIGH, MEDIUM, LOW>",
  "immediate_focus": "<The single most critical survival priority (e.g., Water, Shelter, First Aid, Fire)>",
  "advice_steps": ["A list of clear, actionable steps to address the immediate focus."]
}

User input: "${_userInput.value}"
"""
                val response = withContext(Dispatchers.IO) {
                    RunAnywhere.generate(prompt)
                }

                val startIndex = response.indexOf("{")
                val endIndex = response.lastIndexOf("}")
                if (startIndex != -1 && endIndex != -1) {
                    val jsonString = response.substring(startIndex, endIndex + 1)
                    _diagnosis.value = json.decodeFromString<AiDiagnosis>(jsonString)
                }

            } catch (e: Exception) {
                _diagnosis.value = AiDiagnosis("ERROR", "Error processing request", listOf(e.message ?: "Unknown error"))
            }
        }
    }
}
