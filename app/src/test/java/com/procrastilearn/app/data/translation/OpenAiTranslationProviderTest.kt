package com.procrastilearn.app.data.translation

import com.google.common.truth.Truth.assertThat
import com.openai.client.OpenAIClient
import com.openai.models.chat.completions.ChatCompletion
import com.openai.models.chat.completions.ChatCompletionCreateParams
import com.openai.models.chat.completions.ChatCompletionMessage
import com.procrastilearn.app.domain.model.AiReasoningEffort
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.util.Optional

@OptIn(ExperimentalCoroutinesApi::class)
class OpenAiTranslationProviderTest {
    private val clientFactory = mockk<OpenAiClientFactory>()
    private val client = mockk<OpenAIClient>(relaxed = true)
    private val provider = OpenAiTranslationProvider(clientFactory)

    @Test
    fun `translate returns trimmed content from first choice`() =
        runTest {
            every { clientFactory.create("test-key") } returns client

            val completion = mockk<ChatCompletion>()
            val choice = mockk<ChatCompletion.Choice>()
            val message = mockk<ChatCompletionMessage>()

            every { client.chat().completions().create(any<ChatCompletionCreateParams>()) } returns completion
            every { completion.choices() } returns listOf(choice)
            every { choice.message() } returns message
            every { message.content() } returns Optional.of("  translated text  ")
            every { choice.finishReason() } returns ChatCompletion.Choice.FinishReason.STOP

            val result =
                provider.translate(
                    request(apiKey = "test-key"),
                )

            assertThat(result).isEqualTo("translated text")
            verify { clientFactory.create("test-key") }
            verify { client.chat().completions().create(any()) }
        }

    @Test(expected = IllegalStateException::class)
    fun `translate throws when OpenAI returns blank content`() =
        runTest {
            every { clientFactory.create(any()) } returns client

            val completion = mockk<ChatCompletion>()
            every { client.chat().completions().create(any<ChatCompletionCreateParams>()) } returns completion
            every { completion.choices() } returns emptyList()

            provider.translate(request())
        }

    @Test
    fun `translate sends the requested model, reasoning effort and token limit`() =
        runTest {
            val params = captureParams(request(model = "custom-model", reasoningEffort = AiReasoningEffort.XHIGH))

            assertThat(params.model().asString()).isEqualTo("custom-model")
            assertThat(params.reasoningEffort().get().asString()).isEqualTo("xhigh")
            assertThat(params.maxCompletionTokens().get()).isEqualTo(4000L)
        }

    @Test
    fun `translate omits reasoning effort when it is not to be sent`() =
        runTest {
            val params = captureParams(request(reasoningEffort = AiReasoningEffort.NOT_SENT))

            assertThat(params.reasoningEffort().isPresent).isFalse()
        }

    @Test
    fun `translate rejects a response cut off at the token limit`() =
        runTest {
            every { clientFactory.create(any()) } returns client
            every { client.chat().completions().create(any<ChatCompletionCreateParams>()) } returns
                completion(content = "half an ent", finishReason = ChatCompletion.Choice.FinishReason.LENGTH)

            val result = runCatching { provider.translate(request()) }

            assertThat(result.exceptionOrNull()).hasMessageThat().contains("cut off")
        }

    private suspend fun captureParams(request: AiTranslationRequest): ChatCompletionCreateParams {
        val params = slot<ChatCompletionCreateParams>()
        every { clientFactory.create(any()) } returns client
        every { client.chat().completions().create(capture(params)) } returns
            completion(content = "entry", finishReason = ChatCompletion.Choice.FinishReason.STOP)

        provider.translate(request)

        return params.captured
    }

    private fun completion(
        content: String,
        finishReason: ChatCompletion.Choice.FinishReason,
    ): ChatCompletion {
        val message = mockk<ChatCompletionMessage>()
        every { message.content() } returns Optional.of(content)
        val choice = mockk<ChatCompletion.Choice>()
        every { choice.message() } returns message
        every { choice.finishReason() } returns finishReason
        return mockk { every { choices() } returns listOf(choice) }
    }

    private fun request(
        apiKey: String = "key",
        model: String = "gpt-6-luna",
        reasoningEffort: AiReasoningEffort = AiReasoningEffort.LOW,
    ) = AiTranslationRequest(
        apiKey = apiKey,
        systemPrompt = "sys",
        userPrompt = "user prompt",
        model = model,
        reasoningEffort = reasoningEffort,
    )
}
