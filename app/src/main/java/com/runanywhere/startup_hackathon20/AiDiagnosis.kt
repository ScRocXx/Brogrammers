package com.runanywhere.startup_hackathon20

import kotlinx.serialization.Serializable

@Serializable
data class AiDiagnosis(
    val risk_level: String,
    val immediate_focus: String,
    val advice_steps: List<String>
)
