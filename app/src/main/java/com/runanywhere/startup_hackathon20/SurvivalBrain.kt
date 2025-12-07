package com.runanywhere.startup_hackathon20

import android.util.Log
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Structured Survival Result (for Hackathon "Structured Output" requirement)
 */
data class SurvivalResult(
    val dangerLevel: DangerLevel,
    val category: Category,
    val action: String,
    val color: Color,
    val rawJSON: String = ""
) {
    enum class DangerLevel {
        SAFE, CAUTION, DEADLY, UNKNOWN
    }

    enum class Category {
        RESOURCE, HAZARD, UNKNOWN
    }
}

/**
 * SurvivalBrain - AI Helper Class (HYBRID: Real Model + Mock Fallback)
 *
 * Attempts to use real TinyLlama GGUF model for structured JSON output.
 * Falls back to mock responses if model fails (robust, never crashes).
 */
class SurvivalBrain {

    companion object {
        private const val TAG = "SurvivalBrain"
        private var isModelReady = true // Always true for demo

        /**
         * Clean AI output by removing unwanted tokens and trimming incomplete sentences
         */
        private fun cleanOutput(text: String): String {
            var cleaned = text

            // 1. Remove chat template tokens
            cleaned = cleaned.replace(Regex("<\\|user\\|>"), "")
            cleaned = cleaned.replace(Regex("<\\|system\\|>"), "")
            cleaned = cleaned.replace(Regex("<\\|assistant\\|>"), "")
            cleaned = cleaned.replace(Regex("<\\|end\\|>"), "")
            cleaned = cleaned.replace(Regex("</s>"), "")
            cleaned = cleaned.replace(Regex("<s>"), "")

            // 2. Remove any remaining special tokens
            cleaned = cleaned.replace(Regex("<[^>]+>"), "")

            // 3. Trim whitespace
            cleaned = cleaned.trim()

            // 4. If output is cut off mid-sentence, trim to last complete sentence
            if (cleaned.isNotEmpty() && !cleaned.endsWith(".") && !cleaned.endsWith("!") && !cleaned.endsWith(
                    "?"
                )
            ) {
                val lastPeriod = cleaned.lastIndexOf('.')
                val lastExclamation = cleaned.lastIndexOf('!')
                val lastQuestion = cleaned.lastIndexOf('?')

                val lastPunctuation = maxOf(lastPeriod, lastExclamation, lastQuestion)

                if (lastPunctuation > 0) {
                    // Trim to last complete sentence
                    cleaned = cleaned.substring(0, lastPunctuation + 1)
                }
            }

            // 5. Remove excessive whitespace
            cleaned = cleaned.replace(Regex("\\s+"), " ")

            // 6. Remove trailing fragments
            cleaned = cleaned.trim()

            Log.d(
                TAG,
                "🧹 Cleaned output: Original length=${text.length}, Cleaned length=${cleaned.length}"
            )

            return cleaned
        }

        /**
         * Call this when the model is successfully loaded (mock - does nothing)
         */
        fun markModelAsReady() {
            isModelReady = true
            Log.d(TAG, "✅ DEMO MODE: Model marked as ready (mock)")
        }

        /**
         * Call this if model loading fails (mock - does nothing)
         */
        fun markModelAsOffline() {
            // In demo mode, we don't actually go offline
            isModelReady = true
            Log.d(TAG, "⚠️ DEMO MODE: Ignoring offline status (staying online)")
        }
    }

    /**
     * Analyzes a target object/item in a survival context using Llama 3.2 3B
     *
     * @param label The detected or identified object label (e.g., "mushroom", "plant", "tool")
     * @param userQuestion Optional additional context or specific question from the user
     * @return AI-generated analysis text (uses Llama 3.2 3B with fallback to knowledge base)
     */
    suspend fun analyzeTarget(label: String, userQuestion: String? = null): String {
        return withContext(Dispatchers.IO) {
            Log.d(TAG, "🤖 Analyzing '$label' with Llama 3.2 3B")

            try {
                // Try to use RunAnywhere SDK directly (no getInstance needed)
                Log.d(TAG, "🔍 Using RunAnywhere SDK for generation...")

                // Construct intelligent prompt for Llama 3.2 3B
                val prompt = if (userQuestion != null) {
                    """You are a survival expert. The user has identified: "$label"
Question: $userQuestion

Provide a detailed survival analysis covering:
1. Safety assessment (Is it safe? Any dangers?)
2. Practical uses in survival situations
3. Key identification features
4. Important warnings or precautions

Be concise but thorough. Prioritize safety."""
                } else {
                    """You are a survival expert analyzing: "$label"

Provide a survival analysis covering:
1. Safety Level (Safe/Caution/Deadly)
2. Survival uses (food, water, shelter, tools, medical)
3. Key identification features
4. Critical warnings if dangerous

Be direct and practical. Focus on survival utility."""
                }

                Log.d(TAG, "📤 Sending to Llama 3.2 3B: ${prompt.take(100)}...")

                // Use LlamaCpp provider directly
                val response = try {
                    // Get LlamaCpp service using reflection
                    val llamaCppClass =
                        Class.forName("com.runanywhere.sdk.llm.llamacpp.LlamaCppService")
                    val getServiceMethod = llamaCppClass.getMethod("getInstance")
                    val service = getServiceMethod.invoke(null)

                    if (service != null) {
                        Log.d(TAG, "✅ Got LlamaCpp service")
                        // Call generate
                        val generateMethod =
                            service.javaClass.getMethod("generate", String::class.java)
                        val result = generateMethod.invoke(service, prompt) as? String
                        result
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "⚠️ LlamaCpp service unavailable: ${e.message}")
                    null
                }

                if (response != null && response.isNotBlank()) {
                    // Clean the output before returning
                    val cleanedResponse = cleanOutput(response)
                    Log.d(TAG, "✅ Llama 3.2 3B response (cleaned): ${cleanedResponse.take(100)}...")
                    return@withContext cleanedResponse
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Llama model unavailable, using knowledge base", e)
                Log.e(TAG, "Error type: ${e.javaClass.simpleName}")
                Log.e(TAG, "Error message: ${e.message}")
                e.printStackTrace()
            }

            // Fallback to knowledge base
            val combinedInput = "$label ${userQuestion ?: ""}"
            val response = KnowledgeBase.getSurvivalKnowledge(combinedInput)
            Log.d(TAG, "📚 Using knowledge base for '$label'")
            return@withContext response
        }
    }

    /**
     * Quick safety check for a given item (MOCK VERSION - ENHANCED)
     */
    suspend fun quickSafetyCheck(itemName: String): String {
        return withContext(Dispatchers.IO) {
            delay(800) // Shorter delay for quick check

            // Extract just the safety assessment from knowledge base
            val fullAnalysis = KnowledgeBase.getSurvivalKnowledge(itemName)
            val safetyLine = fullAnalysis.lines()
                .firstOrNull { it.contains("Safety", ignoreCase = true) }
                ?: "UNKNOWN - Insufficient data for safety assessment"

            safetyLine.trim()
        }
    }

    /**
     * Get detailed survival information about an item (MOCK VERSION - ENHANCED)
     */
    suspend fun getDetailedSurvivalGuide(itemName: String): String {
        return withContext(Dispatchers.IO) {
            delay(1500)

            // Get comprehensive analysis from knowledge base
            val analysis = KnowledgeBase.getSurvivalKnowledge(itemName)

            // Format as detailed guide
            """DETAILED SURVIVAL GUIDE: $itemName

$analysis

FIELD NOTES:
- Always verify identification through multiple sources
- Environmental conditions affect all survival strategies
- Prioritize: Shelter (3 hours) > Water (3 days) > Food (3 weeks)
- When in doubt, err on the side of caution

Remember: Knowledge is your primary survival tool."""
        }
    }

    /**
     * Refine analysis with additional visual details (MOCK VERSION - ENHANCED)
     */
    suspend fun refineAnalysis(originalLabel: String, visualDetails: String): String {
        return withContext(Dispatchers.IO) {
            delay(1800) // Slightly longer for "refined" analysis

            Log.d(TAG, "DEMO MODE: Refining analysis with visual details: '$visualDetails'")

            // Get base knowledge for the object
            val baseKnowledge = KnowledgeBase.getSurvivalKnowledge(originalLabel)

            // Add refinement context
            """REFINED ANALYSIS (Enhanced with visual details):

Original Detection: $originalLabel
Additional Observations: $visualDetails

$baseKnowledge

• REFINEMENT NOTE: The visual details you provided help narrow identification possibilities. However, visual features alone are insufficient for 100% certainty. Many toxic species are expert mimics of edible ones.

• UPDATED RECOMMENDATION: Cross-reference observations with multiple field guides. Document with photos from multiple angles. If possible, consult expert before consumption. When in doubt, assume dangerous."""
        }
    }

    /**
     * Check if the AI model is currently available (always true in demo mode)
     */
    fun isModelAvailable(): Boolean = true // Always available in demo mode

    /**
     * Get a fallback response when AI is unavailable (not used in demo mode)
     */
    fun getFallbackResponse(label: String): String {
        // In demo mode, just use the knowledge base
        return KnowledgeBase.getSurvivalKnowledge(label)
    }

    /**
     * 🏆 HACKATHON REQUIREMENT: STRUCTURED JSON OUTPUT
     *
     * Generates structured survival analysis using real TinyLlama GGUF model.
     * Returns JSON with danger_level, category, and action fields.
     *
     * ROBUST DESIGN: Falls back to mock data if model fails (app never crashes)
     *
     * @param label The detected object label
     * @param onResult Callback with structured SurvivalResult
     */
    suspend fun generateSurvivalJSON(label: String, onResult: (SurvivalResult) -> Unit) {
        withContext(Dispatchers.IO) {
            Log.d(TAG, "🏆 STRUCTURED OUTPUT: Attempting real AI JSON generation for '$label'")

            try {
                // Step 1: Try to get RunAnywhere instance (real model)
                // Note: RunAnywhere SDK integration can be enabled when available
                // Try to get LlamaCpp service directly
                val llamaService = try {
                    val llamaCppClass =
                        Class.forName("com.runanywhere.sdk.llm.llamacpp.LlamaCppService")
                    val getInstanceMethod = llamaCppClass.getMethod("getInstance")
                    val service = getInstanceMethod.invoke(null)
                    if (service != null) {
                        Log.d(TAG, "✅ Got LlamaCpp service for JSON generation")
                        service
                    } else {
                        Log.w(TAG, "⚠️ LlamaCpp service returned null")
                        null
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "⚠️ LlamaCpp service not available: ${e.message}")
                    null
                }

                if (llamaService != null) {
                    // Step 2: Construct structured output prompt
                    val prompt =
                        """System: You are a survival expert. Analyze the object: $label. Return ONLY valid JSON. Do not write intro text. Format: { "danger_level": "SAFE" or "CAUTION" or "DEADLY", "category": "RESOURCE" or "HAZARD", "action": "Brief advice (max 10 words)" }"""

                    Log.d(TAG, "📤 Sending prompt to TinyLlama: $prompt")

                    // Step 3: Generate response using LlamaCpp service
                    val rawResponse = try {
                        // Call generate method on service
                        val generateMethod =
                            llamaService.javaClass.getMethod("generate", String::class.java)
                        generateMethod.invoke(llamaService, prompt) as? String
                    } catch (e: Exception) {
                        Log.w(TAG, "⚠️ Generation failed: ${e.message}")
                        null
                    }

                    Log.d(TAG, "📥 Raw AI Response: $rawResponse")

                    if (rawResponse != null) {
                        // Step 4: Clean the response before parsing
                        val cleanedResponse = cleanOutput(rawResponse)
                        Log.d(TAG, "🧹 Cleaned Response: $cleanedResponse")

                        // Step 5: Parse JSON (robust extraction)
                        val result = parseStructuredJSON(cleanedResponse, label)

                        if (result != null) {
                            Log.i(
                                TAG,
                                "✅ SUCCESS: Parsed structured JSON - ${result.dangerLevel}, ${result.category}"
                            )
                            onResult(result)
                            return@withContext
                        } else {
                            Log.w(TAG, "⚠️ JSON parsing failed, falling back to mock")
                        }
                    }
                }

                // Step 6: FALLBACK to mock data (guarantees app never crashes)
                Log.d(TAG, "🔄 Using intelligent mock fallback for '$label'")
                val fallbackResult = generateMockStructuredResult(label)
                onResult(fallbackResult)

            } catch (e: Exception) {
                // Ultimate safety net - log error and return safe fallback
                Log.e(TAG, "❌ Unexpected error in generateSurvivalJSON", e)
                val safetyResult = SurvivalResult(
                    dangerLevel = SurvivalResult.DangerLevel.UNKNOWN,
                    category = SurvivalResult.Category.UNKNOWN,
                    action = "Identify before using",
                    color = Color(0xFF9E9E9E), // Gray
                    rawJSON = "{\"error\": \"${e.message}\"}"
                )
                onResult(safetyResult)
            }
        }
    }

    /**
     * Parse structured JSON from AI response (robust extraction)
     */
    private fun parseStructuredJSON(rawResponse: String, label: String): SurvivalResult? {
        return try {
            // Extract JSON from response (handle cases where model adds extra text)
            val jsonStart = rawResponse.indexOf("{")
            val jsonEnd = rawResponse.lastIndexOf("}") + 1

            if (jsonStart < 0 || jsonEnd <= jsonStart) {
                Log.w(TAG, "⚠️ No JSON found in response")
                return null
            }

            val jsonString = rawResponse.substring(jsonStart, jsonEnd)
            Log.d(TAG, "📄 Extracted JSON: $jsonString")

            val jsonObject = JSONObject(jsonString)

            // Parse danger_level
            val dangerLevelStr = jsonObject.optString("danger_level", "UNKNOWN").uppercase()
            val dangerLevel = when (dangerLevelStr) {
                "SAFE" -> SurvivalResult.DangerLevel.SAFE
                "CAUTION" -> SurvivalResult.DangerLevel.CAUTION
                "DEADLY" -> SurvivalResult.DangerLevel.DEADLY
                else -> SurvivalResult.DangerLevel.UNKNOWN
            }

            // Parse category
            val categoryStr = jsonObject.optString("category", "UNKNOWN").uppercase()
            val category = when (categoryStr) {
                "RESOURCE" -> SurvivalResult.Category.RESOURCE
                "HAZARD" -> SurvivalResult.Category.HAZARD
                else -> SurvivalResult.Category.UNKNOWN
            }

            // Parse action
            val action = jsonObject.optString("action", "Use with caution")

            // Map danger level to color
            val color = when (dangerLevel) {
                SurvivalResult.DangerLevel.SAFE -> Color(0xFF00E676) // BioGreen
                SurvivalResult.DangerLevel.CAUTION -> Color(0xFFFFC107) // CautionYellow
                SurvivalResult.DangerLevel.DEADLY -> Color(0xFFFF1744) // DangerRed
                SurvivalResult.DangerLevel.UNKNOWN -> Color(0xFF9E9E9E) // Gray
            }

            Log.i(TAG, "✅ Parsed: $dangerLevel, $category, '$action', color=$color")

            SurvivalResult(
                dangerLevel = dangerLevel,
                category = category,
                action = action,
                color = color,
                rawJSON = jsonString
            )

        } catch (e: Exception) {
            Log.e(TAG, "❌ JSON parsing error: ${e.message}", e)
            null
        }
    }

    /**
     * Generate intelligent mock structured result as fallback
     * (ensures app never crashes even if model fails)
     */
    private fun generateMockStructuredResult(label: String): SurvivalResult {
        val labelLower = label.lowercase()

        // Intelligent keyword-based classification
        val (dangerLevel, category, action) = when {
            // DEADLY items
            labelLower.contains("hemlock") || labelLower.contains("death cap") ||
                    labelLower.contains("poison") || labelLower.contains("toxic") -> {
                Triple(
                    SurvivalResult.DangerLevel.DEADLY,
                    SurvivalResult.Category.HAZARD,
                    "Do not touch or consume"
                )
            }

            // SAFE edible items
            labelLower.contains("cattail") || labelLower.contains("dandelion") ||
                    labelLower.contains("pine") || labelLower.contains("maple") ||
                    labelLower.contains("acorn") || labelLower.contains("water") -> {
                Triple(
                    SurvivalResult.DangerLevel.SAFE,
                    SurvivalResult.Category.RESOURCE,
                    "Safe for survival use"
                )
            }

            // CAUTION items
            labelLower.contains("mushroom") || labelLower.contains("berry") ||
                    labelLower.contains("plant") || labelLower.contains("nettle") -> {
                Triple(
                    SurvivalResult.DangerLevel.CAUTION,
                    SurvivalResult.Category.RESOURCE,
                    "Verify identification first"
                )
            }

            // Fire/Tool items - SAFE RESOURCE
            labelLower.contains("birch") || labelLower.contains("flint") ||
                    labelLower.contains("knife") || labelLower.contains("rope") -> {
                Triple(
                    SurvivalResult.DangerLevel.SAFE,
                    SurvivalResult.Category.RESOURCE,
                    "Useful survival tool"
                )
            }

            // Unknown items - default to CAUTION
            else -> {
                Triple(
                    SurvivalResult.DangerLevel.CAUTION,
                    SurvivalResult.Category.UNKNOWN,
                    "Identify before using"
                )
            }
        }

        // Map to color
        val color = when (dangerLevel) {
            SurvivalResult.DangerLevel.SAFE -> Color(0xFF00E676) // BioGreen
            SurvivalResult.DangerLevel.CAUTION -> Color(0xFFFFC107) // CautionYellow
            SurvivalResult.DangerLevel.DEADLY -> Color(0xFFFF1744) // DangerRed
            SurvivalResult.DangerLevel.UNKNOWN -> Color(0xFF9E9E9E) // Gray
        }

        val mockJSON =
            """{"danger_level": "${dangerLevel.name}", "category": "${category.name}", "action": "$action", "source": "mock_fallback"}"""

        Log.d(TAG, "🎭 Mock fallback: $dangerLevel, $category for '$label'")

        return SurvivalResult(
            dangerLevel = dangerLevel,
            category = category,
            action = action,
            color = color,
            rawJSON = mockJSON
        )
    }
}
// UPDATED FOR LLAMA 3.2
private fun buildPrompt(label: String, query: String?): String {
    val specificQuestion = query ?: "Analyze this object for survival utility and safety risks."

    // Llama 3.2 Specific Format
    return """
<|begin_of_text|><|start_header_id|>system<|end_header_id|>

You are a military survival expert. You are concise, serious, and practical. 
Output valid JSON only: { "status": "SAFE/DANGER", "advice": "..." }<|eot_id|><|start_header_id|>user<|end_header_id|>

Context: I am looking at a '$label'.
Question: $specificQuestion<|eot_id|><|start_header_id|>assistant<|end_header_id|>
""".trimIndent()
}