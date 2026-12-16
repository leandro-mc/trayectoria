package com.edumora.trayectoria.unit.ai

import com.edumora.trayectoria.infrastructure.ai.provider.SpringAiProvider
import com.edumora.trayectoria.shared.exception.InternalException
import com.edumora.trayectoria.unit.support.mockOf
import com.edumora.trayectoria.unit.support.whenever
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito
import org.springframework.ai.chat.client.ChatClient
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * SpringAiProvider talks to OpenAI through Spring AI's fluent ChatClient. Here the ChatClient is a
 * Mockito double with deep stubs, so no request ever leaves the test.
 */
@DisplayName("SpringAiProvider (unit, ChatClient replaced by a mock)")
class SpringAiProviderTest {

    private val chatClient: ChatClient = Mockito.mock(ChatClient::class.java, Mockito.RETURNS_DEEP_STUBS)
    private lateinit var provider: SpringAiProvider

    @BeforeEach
    fun setUp() {
        val builder = mockOf<ChatClient.Builder>()
        whenever(builder.build()).thenReturn(chatClient)
        provider = SpringAiProvider(builder)
    }

    private fun modelAnswers(answer: String?) {
        whenever(chatClient.prompt().system(anyString()).user(anyString()).call().content()).thenReturn(answer)
    }

    private fun modelFails() {
        whenever(chatClient.prompt().system(anyString()).user(anyString()).call().content())
            .thenThrow(RuntimeException("401 Unauthorized from the provider, key sk-secret"))
    }

    @Test
    @DisplayName("generate returns the text answered by the model")
    fun `generate returns text`() {
        // Verifies: REQ-AI-008
        modelAnswers("Hello candidate")

        assertEquals("Hello candidate", provider.generate("system", "user"))
    }

    @Test
    @DisplayName("generateJson strips the Markdown fences the model sometimes adds")
    fun `generateJson strips fences`() {
        // Verifies: REQ-AI-008
        modelAnswers("```json\n{\"summary\":\"ok\"}\n```")

        assertEquals("{\"summary\":\"ok\"}", provider.generateJson("system", "user"))
    }

    @Test
    @DisplayName("a failure of the client becomes an InternalException that does not repeat the provider's message")
    fun `client failure is wrapped`() {
        // Verifies: REQ-AI-008
        modelFails()

        val error = assertFailsWith<InternalException> { provider.generate("system", "user") }
        val jsonError = assertFailsWith<InternalException> { provider.generateJson("system", "user") }

        assertEquals("AI service unavailable. Please try again later.", error.message)
        assertEquals("AI service unavailable. Please try again later.", jsonError.message)
    }

    @Test
    @DisplayName("a null answer becomes an InternalException")
    fun `null answer`() {
        // Verifies: REQ-AI-008
        modelAnswers(null)

        assertFailsWith<InternalException> { provider.generate("system", "user") }
        assertFailsWith<InternalException> { provider.generateJson("system", "user") }
    }

    @Test
    @DisplayName("an empty text answer is returned as it is, unlike the Gemini provider (Finding HAL-005)")
    fun `blank answer is accepted`() {
        // Verifies: REQ-AI-008
        // Characterization test: only null is rejected. See docs/testing/hallazgos.md, HAL-005.
        modelAnswers("")

        assertEquals("", provider.generate("system", "user"))
    }
}
