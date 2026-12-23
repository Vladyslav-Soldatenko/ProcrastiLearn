package com.procrastilearn.app.data.translation

import com.procrastilearn.app.domain.model.AiReasoningEffort

data class AiTranslationRequest(
    val apiKey: String,
    val systemPrompt: String,
    val userPrompt: String,
    val model: String,
    val reasoningEffort: AiReasoningEffort,
)

fun interface AiTranslationProvider {
    suspend fun translate(request: AiTranslationRequest): String
}
