package com.procrastilearn.app.data.translation

import com.openai.client.OpenAIClient
import com.openai.client.okhttp.OpenAIOkHttpClient
import com.openai.models.ReasoningEffort
import com.openai.models.chat.completions.ChatCompletion
import com.openai.models.chat.completions.ChatCompletionCreateParams
import javax.inject.Inject

private const val MAX_COMPLETION_TOKENS = 4000L

class OpenAiTranslationProvider @Inject constructor(
    private val clientFactory: OpenAiClientFactory,
) : AiTranslationProvider {
    override suspend fun translate(request: AiTranslationRequest): String {
        val client: OpenAIClient = clientFactory.create(request.apiKey)

        val params =
            ChatCompletionCreateParams
                .builder()
                .model(request.model)
                .addSystemMessage(request.systemPrompt)
                .addUserMessage(request.userPrompt)
                .maxCompletionTokens(MAX_COMPLETION_TOKENS)
                .apply { request.reasoningEffort.apiValue?.let { reasoningEffort(ReasoningEffort.of(it)) } }
                .build()

        val choice =
            client
                .chat()
                .completions()
                .create(params)
                .choices()
                .firstOrNull()
        check(choice?.finishReason() != ChatCompletion.Choice.FinishReason.LENGTH) {
            "OpenAI response was cut off at the token limit. Try a lower reasoning effort."
        }
        val text =
            choice
                ?.message()
                ?.content()
                ?.orElse("")
                ?.trim()
                .orEmpty()

        if (text.isBlank()) error("OpenAI returned an empty response")
        return text
    }
}

class OpenAiClientFactory @Inject constructor() {
    fun create(apiKey: String): OpenAIClient =
        OpenAIOkHttpClient
            .builder()
            .apiKey(apiKey)
            .build()
}
